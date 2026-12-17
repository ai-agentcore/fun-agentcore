package client

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// apiPrefix 是 server 端给所有 @RestController 加的全局前缀。
// 见 WebMvcConfig.configurePathMatch -> addPathPrefix("/api", ...)。
const apiPrefix = "/api"

// Role 是登录角色,决定登录路径、请求体字段与 token cookie 名。
type Role string

const (
	RoleUser  Role = "user"
	RoleAdmin Role = "admin"
)

// loginSpec 描述某个角色的登录方式。
type loginSpec struct {
	path       string // 登录路径(不含 /api 前缀)
	accountKey string // 请求体里账号字段名
	cookieName string // token 所在的 Set-Cookie 名
}

func (r Role) spec() (loginSpec, error) {
	switch r {
	case RoleUser:
		// 对外名 user,接口仍是 developer 侧。见 CommonConstants.AUTH_TOKEN_COOKIE_DEVELOPER
		return loginSpec{"/developer/login", "email", "auth_token_developer"}, nil
	case RoleAdmin:
		// 见 CommonConstants.AUTH_TOKEN_COOKIE_ADMIN
		return loginSpec{"/admins/login", "username", "auth_token_admin"}, nil
	default:
		return loginSpec{}, fmt.Errorf("不支持的角色: %s(可选 user / admin)", r)
	}
}

// envelope 对应 server 端统一返回体 com.funagent.core.response.Response。
type envelope struct {
	Code            string          `json:"code"`
	Message         string          `json:"message"`
	Data            json.RawMessage `json:"data"`
	SuccessResponse bool            `json:"successResponse"`
}

// Client 是 funagent-server 的 HTTP 客户端。
type Client struct {
	endpoint string
	token    string
	http     *http.Client
}

// New 创建一个已带鉴权 token 的客户端。
func New(endpoint, token string) *Client {
	return &Client{
		endpoint: strings.TrimRight(endpoint, "/"),
		token:    token,
		http:     &http.Client{Timeout: 30 * time.Second},
	}
}

// Login 按角色(developer/admin)用账号密码登录,从 Set-Cookie 取出 access-token 返回。
// account: developer 传邮箱,admin 传用户名。
func Login(endpoint string, role Role, account, password string) (string, error) {
	spec, err := role.spec()
	if err != nil {
		return "", err
	}
	endpoint = strings.TrimRight(endpoint, "/")
	body, _ := json.Marshal(map[string]string{spec.accountKey: account, "password": password})
	loginURL, err := apiURL(endpoint, spec.path, nil)
	if err != nil {
		return "", err
	}
	req, err := http.NewRequest(http.MethodPost, loginURL, bytes.NewReader(body))
	if err != nil {
		return "", err
	}
	req.Header.Set("Content-Type", "application/json")

	hc := &http.Client{Timeout: 30 * time.Second}
	resp, err := hc.Do(req)
	if err != nil {
		return "", fmt.Errorf("请求 server 失败: %w", err)
	}
	defer resp.Body.Close()
	raw, _ := io.ReadAll(resp.Body)

	if resp.StatusCode != http.StatusOK {
		return "", fmt.Errorf("登录失败 (HTTP %d): %s", resp.StatusCode, decodeErr(raw))
	}
	// token 在 Set-Cookie 里(developer: auth_token_developer / admin: auth_token_admin)。
	for _, ck := range resp.Cookies() {
		if ck.Name == spec.cookieName && ck.Value != "" {
			return ck.Value, nil
		}
	}
	// admin 登录 body 里也带 access_token,作为兜底。
	var env envelope
	if json.Unmarshal(raw, &env) == nil && env.SuccessResponse && len(env.Data) > 0 {
		var d struct {
			AccessToken string `json:"access_token"`
		}
		if json.Unmarshal(env.Data, &d) == nil && d.AccessToken != "" {
			return d.AccessToken, nil
		}
	}
	return "", fmt.Errorf("登录响应中未找到 %s cookie 或 access_token", spec.cookieName)
}

// Get 发起 GET 请求,把统一返回体的 data 反序列化到 out。
func (c *Client) Get(path string, out any) error {
	return c.do(http.MethodGet, path, nil, nil, out)
}

// Post 发起 POST 请求(body 会被 JSON 序列化),data 反序列化到 out。
func (c *Client) Post(path string, in, out any) error {
	return c.do(http.MethodPost, path, nil, in, out)
}

func (c *Client) Put(path string, in, out any) error {
	return c.do(http.MethodPut, path, nil, in, out)
}

func (c *Client) Delete(path string) error {
	return c.do(http.MethodDelete, path, nil, nil, nil)
}

// GetQ 带 query 参数的 GET。
func (c *Client) GetQ(path string, query url.Values, out any) error {
	return c.do(http.MethodGet, path, query, nil, out)
}

// Raw 发起任意请求,返回统一返回体中的 data 原始 JSON(用于 fun api 透传)。
func (c *Client) Raw(method, path string, query url.Values, in any) (json.RawMessage, error) {
	var data json.RawMessage
	err := c.do(method, path, query, in, &rawSink{&data})
	return data, err
}

// rawSink 让 do 把 data 原样塞回,而非按类型反序列化。
type rawSink struct{ dst *json.RawMessage }

func (c *Client) do(method, path string, query url.Values, in, out any) error {
	var reader io.Reader
	if in != nil {
		b, err := json.Marshal(in)
		if err != nil {
			return err
		}
		reader = bytes.NewReader(b)
	}
	reqURL, err := apiURL(c.endpoint, path, query)
	if err != nil {
		return err
	}
	req, err := http.NewRequest(method, reqURL, reader)
	if err != nil {
		return err
	}
	req.Header.Set("Authorization", "Bearer "+c.token)
	if in != nil {
		req.Header.Set("Content-Type", "application/json")
	}

	resp, err := c.http.Do(req)
	if err != nil {
		return fmt.Errorf("请求 server 失败: %w", err)
	}
	defer resp.Body.Close()
	raw, readErr := io.ReadAll(resp.Body)
	if readErr != nil {
		return fmt.Errorf("读取 server 响应失败: %w", readErr)
	}

	if resp.StatusCode == http.StatusUnauthorized || resp.StatusCode == http.StatusForbidden {
		return fmt.Errorf("鉴权失败 (HTTP %d),token 可能已过期,请重新 fun login", resp.StatusCode)
	}
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return fmt.Errorf("server 返回错误 (HTTP %d): %s", resp.StatusCode, decodeErr(raw))
	}
	// Some inherited actions (notably administrator logout) return no JSON body.
	if len(bytes.TrimSpace(raw)) == 0 {
		return nil
	}

	var env envelope
	if err := json.Unmarshal(raw, &env); err != nil {
		return fmt.Errorf("解析响应失败 (HTTP %d): %s", resp.StatusCode, string(raw))
	}
	if !env.SuccessResponse {
		return fmt.Errorf("server 返回错误 [%s]: %s", env.Code, env.Message)
	}
	if out == nil {
		return nil
	}
	if sink, ok := out.(*rawSink); ok {
		*sink.dst = env.Data
		return nil
	}
	if len(env.Data) > 0 {
		if err := json.Unmarshal(env.Data, out); err != nil {
			return fmt.Errorf("解析 data 失败: %w", err)
		}
	}
	return nil
}

// Accept a server root or API root and paths copied directly from API docs.
// Merge path and --query parameters rather than appending a second question mark.
func apiURL(endpoint, path string, query url.Values) (string, error) {
	base, err := url.Parse(strings.TrimRight(strings.TrimSpace(endpoint), "/"))
	if err != nil || base.Host == "" || (base.Scheme != "http" && base.Scheme != "https") || base.RawQuery != "" || base.Fragment != "" || base.User != nil {
		return "", fmt.Errorf("endpoint 必须是有效的 HTTP/HTTPS 服务地址")
	}
	pathURL, err := url.Parse(path)
	if err != nil || pathURL.IsAbs() || pathURL.Host != "" || pathURL.Fragment != "" {
		return "", fmt.Errorf("API path 必须是相对服务的路径")
	}
	basePath := strings.TrimSuffix(strings.TrimRight(base.EscapedPath(), "/"), apiPrefix)
	apiPath := "/" + strings.TrimLeft(pathURL.EscapedPath(), "/")
	if apiPath == apiPrefix {
		apiPath = ""
	} else {
		apiPath = strings.TrimPrefix(apiPath, apiPrefix+"/")
		if !strings.HasPrefix(apiPath, "/") {
			apiPath = "/" + apiPath
		}
	}
	joined, err := url.Parse(base.Scheme + "://" + base.Host + basePath + apiPrefix + apiPath)
	if err != nil {
		return "", err
	}
	values := pathURL.Query()
	for key, items := range query {
		for _, item := range items {
			values.Add(key, item)
		}
	}
	joined.RawQuery = values.Encode()
	return joined.String(), nil
}

func decodeErr(raw []byte) string {
	var env envelope
	if json.Unmarshal(raw, &env) == nil && env.Message != "" {
		return fmt.Sprintf("[%s] %s", env.Code, env.Message)
	}
	if len(raw) == 0 {
		return "(空响应)"
	}
	return string(raw)
}
