package com.funagent.service.feishu;

import com.lark.oapi.Client;
import com.lark.oapi.service.auth.v3.model.InternalTenantAccessTokenReq;
import com.lark.oapi.service.auth.v3.model.InternalTenantAccessTokenReqBody;
import com.lark.oapi.service.auth.v3.model.InternalTenantAccessTokenResp;
import com.lark.oapi.service.docx.v1.model.RawContentDocumentReq;
import com.lark.oapi.service.docx.v1.model.RawContentDocumentResp;
import com.lark.oapi.service.docx.v1.model.RawContentDocumentRespBody;
import com.lark.oapi.service.wiki.v2.model.ListSpaceNodeReq;
import com.lark.oapi.service.wiki.v2.model.ListSpaceNodeResp;
import com.lark.oapi.service.wiki.v2.model.ListSpaceNodeRespBody;
import com.lark.oapi.service.wiki.v2.model.ListSpaceReq;
import com.lark.oapi.service.wiki.v2.model.ListSpaceResp;
import com.lark.oapi.service.wiki.v2.model.ListSpaceRespBody;
import com.lark.oapi.service.wiki.v2.model.Node;
import com.lark.oapi.service.wiki.v2.model.Space;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
public class FeishuOpenApiClient {

    private static final int WIKI_PAGE_SIZE = 50;
    private static final int WIKI_LIST_SPACE_MAX_PAGES = 50;
    private static final int WIKI_LIST_NODE_MAX_PAGES = 50;

    public void assertInternalTenantTokenOk(String appId, String appSecret) throws Exception {
        Client client = Client.newBuilder(appId, appSecret).build();
        InternalTenantAccessTokenReq req =
                InternalTenantAccessTokenReq.newBuilder()
                        .internalTenantAccessTokenReqBody(
                                InternalTenantAccessTokenReqBody.newBuilder()
                                        .appId(appId)
                                        .appSecret(appSecret)
                                        .build())
                        .build();
        InternalTenantAccessTokenResp resp = client.auth().v3().tenantAccessToken().internal(req);
        if (!resp.success()) {
            log.warn(
                    "Feishu internal tenant token failed code={} msg={} reqId={}",
                    resp.getCode(),
                    resp.getMsg(),
                    resp.getRequestId());
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER,
                    "飞书鉴权失败: " + (StringUtils.hasText(resp.getMsg()) ? resp.getMsg() : "unknown"));
        }
    }

    public List<Space> listAllWikiSpaces(String appId, String appSecret) throws Exception {
        assertInternalTenantTokenOk(appId, appSecret);
        Client client = Client.newBuilder(appId, appSecret).build();
        List<Space> out = new ArrayList<>();
        String pageToken = null;
        for (int page = 0; page < WIKI_LIST_SPACE_MAX_PAGES; page++) {
            ListSpaceReq listReq =
                    ListSpaceReq.newBuilder().pageSize(WIKI_PAGE_SIZE).pageToken(pageToken).build();
            ListSpaceResp resp = client.wiki().space().list(listReq);
            if (!resp.success()) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR,
                        "飞书列出知识空间失败: "
                                + (StringUtils.hasText(resp.getMsg()) ? resp.getMsg() : "unknown"));
            }
            ListSpaceRespBody body = resp.getData();
            if (body != null && body.getItems() != null) {
                Collections.addAll(out, body.getItems());
            }
            if (body == null || !Boolean.TRUE.equals(body.getHasMore())) {
                break;
            }
            pageToken = body.getPageToken();
            if (!StringUtils.hasText(pageToken)) {
                break;
            }
        }
        return out;
    }

    /** 拉平分页：同一 parent 下所有节点 */
    public List<Node> listAllWikiSpaceNodesForParent(
            String appId, String appSecret, String wikiSpaceId, String parentNodeToken) throws Exception {
        Client client = Client.newBuilder(appId, appSecret).build();
        List<Node> all = new ArrayList<>();
        String pageToken = null;
        for (int page = 0; page < WIKI_LIST_NODE_MAX_PAGES; page++) {
            ListSpaceNodeReq.Builder b =
                    ListSpaceNodeReq.newBuilder().spaceId(wikiSpaceId).pageSize(WIKI_PAGE_SIZE).pageToken(pageToken);
            if (StringUtils.hasText(parentNodeToken)) {
                b.parentNodeToken(parentNodeToken);
            }
            ListSpaceNodeResp resp = client.wiki().spaceNode().list(b.build());
            if (!resp.success()) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR,
                        "飞书列出节点失败: " + (StringUtils.hasText(resp.getMsg()) ? resp.getMsg() : "unknown"));
            }
            ListSpaceNodeRespBody body = resp.getData();
            if (body != null && body.getItems() != null) {
                Collections.addAll(all, body.getItems());
            }
            if (body == null || !Boolean.TRUE.equals(body.getHasMore())) {
                break;
            }
            pageToken = body.getPageToken();
            if (!StringUtils.hasText(pageToken)) {
                break;
            }
        }
        return all;
    }

    public String fetchDocxRawContent(String appId, String appSecret, String documentId) throws Exception {
        Client client = Client.newBuilder(appId, appSecret).build();
        RawContentDocumentReq req =
                RawContentDocumentReq.newBuilder().documentId(documentId).lang(0).build();
        RawContentDocumentResp resp = client.docx().v1().document().rawContent(req);
        if (!resp.success()) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    "飞书获取文档正文失败: " + (StringUtils.hasText(resp.getMsg()) ? resp.getMsg() : "unknown"));
        }
        RawContentDocumentRespBody body = resp.getData();
        if (body == null || !StringUtils.hasText(body.getContent())) {
            return "";
        }
        return body.getContent();
    }

    public byte[] toUtf8Bytes(String text) {
        return text != null ? text.getBytes(StandardCharsets.UTF_8) : new byte[0];
    }
}
