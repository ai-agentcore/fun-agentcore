package output

import (
	"encoding/json"
	"fmt"
	"os"
	"strings"
	"text/tabwriter"
)

// Format 是输出格式。
type Format string

const (
	FormatTable Format = "table"
	FormatJSON  Format = "json"
)

// JSON 美化打印任意值。
func JSON(v any) error {
	b, err := json.MarshalIndent(v, "", "  ")
	if err != nil {
		return err
	}
	fmt.Println(string(b))
	return nil
}

// Raw 美化打印一段原始 JSON(nil/空则打印 null)。
func Raw(data json.RawMessage) error {
	if len(data) == 0 {
		fmt.Println("null")
		return nil
	}
	var v any
	if err := json.Unmarshal(data, &v); err != nil {
		fmt.Println(string(data))
		return nil
	}
	return JSON(v)
}

// Table 从一组对象里挑选列渲染表格。
// items 为对象数组的原始 JSON;cols 为要展示的字段(按 json key)。
func Table(data json.RawMessage, cols []string) error {
	var rows []map[string]any
	if err := json.Unmarshal(data, &rows); err != nil {
		// 不是数组,回退成 JSON。
		return Raw(data)
	}
	if len(rows) == 0 {
		fmt.Println("(空)")
		return nil
	}
	w := tabwriter.NewWriter(os.Stdout, 0, 4, 2, ' ', 0)
	fmt.Fprintln(w, strings.Join(upper(cols), "\t"))
	for _, r := range rows {
		cells := make([]string, len(cols))
		for i, c := range cols {
			cells[i] = cell(field(r, c))
		}
		fmt.Fprintln(w, strings.Join(cells, "\t"))
	}
	return w.Flush()
}

// Nested DTO fields, such as effective.accessMode, remain nested in JSON output.
func field(row map[string]any, path string) any {
	var current any = row
	for _, part := range strings.Split(path, ".") {
		object, ok := current.(map[string]any)
		if !ok {
			return nil
		}
		current = object[part]
	}
	return current
}

func upper(ss []string) []string {
	out := make([]string, len(ss))
	for i, s := range ss {
		out[i] = strings.ToUpper(s)
	}
	return out
}

func cell(v any) string {
	if v == nil {
		return "-"
	}
	switch t := v.(type) {
	case string:
		if t == "" {
			return "-"
		}
		return t
	case float64:
		if t == float64(int64(t)) {
			return fmt.Sprintf("%d", int64(t))
		}
		return fmt.Sprintf("%g", t)
	case bool:
		return fmt.Sprintf("%t", t)
	default:
		b, _ := json.Marshal(v)
		return string(b)
	}
}
