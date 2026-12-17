import React, { useEffect, useState } from "react";
import { Loader2, Pencil, Users, Lock, X } from "lucide-react";
import { toast } from "sonner";
import { Button } from "../components/ui/button";
import AdminConfigModal from "../components/settings/AdminConfigModal";
import AliyunConfigModal from "../components/settings/AliyunConfigModal";
import { AgentAdvancedSettingsPanel } from "../components/settings/AgentAdvancedSettingsPanel";
import {
  type AdminInfo,
  type AliyunConfig,
  type DingtalkConfig,
  type FeishuConfig,
  type SsoConfig,
  type WecomConfig,
  fetchAdminInfo,
  fetchAllowUserRegistration,
  fetchCredentials,
  fetchDingtalkConfig,
  fetchFeishuConfig,
  fetchSsoConfig,
  fetchWecomConfig,
  updateAdminPassword,
  updateAliyunConfig,
  updateAllowUserRegistration,
  updateDingtalkConfig,
  updateFeishuConfig,
  updateSsoConfig,
  updateWecomConfig,
  uploadWecomTrustedDomainVerifyFile,
} from "../services/settings";

const SettingsPage: React.FC = () => {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [admin, setAdmin] = useState<AdminInfo>({
    adminId: "",
    username: "admin",
  });
  const [credentials, setCredentials] = useState<AliyunConfig>({
    accessKeyId: "",
    accessKeySecretMasked: "",
    aliyunUid: null,
  });
  const [allowRegistration, setAllowRegistration] = useState(true);
  const [sso, setSso] = useState<SsoConfig | null>(null);
  const [wecom, setWecom] = useState<WecomConfig | null>(null);
  const [feishu, setFeishu] = useState<FeishuConfig | null>(null);
  const [dingtalk, setDingtalk] = useState<DingtalkConfig | null>(null);
  const [saving, setSaving] = useState<string | null>(null);
  const [modal, setModal] = useState<"admin" | "credential" | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [info, credential, registration, oidc, wx, fs, dd] =
        await Promise.all([
          fetchAdminInfo(),
          fetchCredentials(),
          fetchAllowUserRegistration(),
          fetchSsoConfig(),
          fetchWecomConfig(),
          fetchFeishuConfig(),
          fetchDingtalkConfig(),
        ]);
      setAdmin(info);
      setCredentials(credential);
      setAllowRegistration(registration);
      setSso(oidc);
      setWecom(wx);
      setFeishu(fs);
      setDingtalk(dd);
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "系统设置加载失败");
    } finally {
      setLoading(false);
    }
  };
  useEffect(() => {
    void load();
  }, []);

  const save = async (key: string, action: () => Promise<void>) => {
    setSaving(key);
    try {
      await action();
      toast.success("设置已保存");
    } finally {
      setSaving(null);
    }
  };
  const openModal = (value: "admin" | "credential") => {
    setModalError(null);
    setModal(value);
  };
  const modalSave = async (key: string, action: () => Promise<void>) => {
    setModalError(null);
    try {
      await save(key, action);
    } catch (caught) {
      setModalError(caught instanceof Error ? caught.message : "保存失败");
      throw caught;
    }
  };

  if (loading)
    return (
      <div className="flex justify-center py-20 text-sm text-gray-500">
        <Loader2 className="mr-2 h-5 w-5 animate-spin" />
        加载系统设置...
      </div>
    );
  if (error)
    return (
      <div className="space-y-3 py-12 text-center">
        <p className="text-sm text-red-600">{error}</p>
        <Button onClick={() => void load()}>重试</Button>
      </div>
    );

  return (
    <div className="relative min-h-0 flex-1 overflow-y-auto p-8">
      <div className="mb-8">
        <h1 className="mb-2 text-3xl font-bold text-gray-900">系统设置</h1>
        <p className="text-gray-600">配置系统参数和服务设置</p>
      </div>
      <div className="space-y-6">
        <Section title="管理员配置">
          <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Info label="管理员用户名" value={admin.username} />
            <div className="min-w-0">
              <dt className="mb-1 text-sm font-medium text-gray-900">
                管理员密码
              </dt>
              <dd className="flex items-center gap-2">
                <p className="min-w-0 flex-1 rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-sm text-gray-900">
                  ********
                </p>
                <button
                  type="button"
                  className="rounded-lg p-2 text-gray-700 hover:bg-gray-100"
                  title="修改管理员密码"
                  aria-label="修改管理员密码"
                  onClick={() => openModal("admin")}
                >
                  <Pencil className="h-4 w-4" />
                </button>
              </dd>
            </div>
            <Info
              label="最后登录时间"
              value={
                admin.lastLoginTime
                  ? new Date(admin.lastLoginTime).toLocaleString("zh-CN")
                  : "暂无记录"
              }
            />
          </dl>
        </Section>
        <Section
          title="阿里云 AK/SK 配置"
          action={
            <button
              type="button"
              className="rounded-lg p-2 text-gray-700 hover:bg-gray-100"
              title="编辑阿里云 AK/SK 配置"
              aria-label="编辑阿里云 AK/SK 配置"
              onClick={() => openModal("credential")}
            >
              <Pencil className="h-4 w-4" />
            </button>
          }
        >
          <p className="rounded-lg border border-gray-200 bg-gray-50 p-3 text-xs text-gray-600">
            用于调用阿里云 API 服务，请确保 AccessKey 具有相应权限。
          </p>
          <dl className="mt-4 space-y-4">
            <Info
              label="阿里云账号 UID"
              value={credentials.aliyunUid}
              hint="与当前凭证所属账号一致；保存访问密钥后将自动更新"
            />
            <Info label="AccessKey ID" value={credentials.accessKeyId} />
            <Info
              label="AccessKey Secret"
              value={credentials.accessKeySecretMasked}
            />
          </dl>
        </Section>
        <Section title="系统认证配置">
          <div className="flex items-center justify-between gap-4 rounded-lg border border-gray-200 bg-gray-50 p-4">
            <div className="flex items-center gap-3">
              <Users className="h-5 w-5 shrink-0 text-gray-700" />
              <div>
                <h4 className="text-sm font-medium text-gray-900">
                  用户注册登录
                </h4>
                <p className="mt-1 text-xs text-gray-500">
                  允许用户自行注册账号
                </p>
              </div>
            </div>
            <Switch
              label="允许用户注册"
              checked={allowRegistration}
              disabled={saving !== null}
              onChange={(next) => {
                void save("registration", async () =>
                  setAllowRegistration(await updateAllowUserRegistration(next)),
                ).catch((reason) =>
                  toast.error(
                    reason instanceof Error ? reason.message : "保存失败",
                  ),
                );
              }}
            />
          </div>
          {sso && (
            <LoginMethod
              title="单点登录（SSO）"
              description="通过 OIDC 接入企业身份认证"
              config={sso}
              enabledKey="useSso"
              summary={sso.clientId}
              fields={[
                ["clientId", "Client ID"],
                ["clientSecret", "Client Secret", "password"],
                ["scope", "Scope"],
                ["authorizationUri", "Authorization URI"],
                ["tokenUri", "Token URI"],
                ["issuerUri", "Issuer URI"],
                ["redirectUri", "登录成功跳转 URL"],
              ]}
              onSave={async (next) => {
                await save("sso", async () =>
                  setSso(
                    await updateSsoConfig({ ...next, ssoProtocolType: "OIDC" }),
                  ),
                );
              }}
            />
          )}
          {wecom && (
            <LoginMethod
              title="企业微信登录"
              description="使用企业微信账号登录"
              config={wecom}
              enabledKey="wecomEnabled"
              summary={wecom.wecomCorpId}
              fields={[
                ["wecomCorpId", "Corp ID"],
                ["wecomAgentId", "Agent ID"],
                ["wecomSecret", "Secret", "password"],
                ["redirectUri", "登录成功跳转 URL"],
              ]}
              onSave={async (next) => {
                await save("wecom", async () =>
                  setWecom(await updateWecomConfig(next)),
                );
              }}
              uploadFile={async (file) => {
                const name = await uploadWecomTrustedDomainVerifyFile(file);
                setWecom((current) =>
                  current
                    ? { ...current, trustedDomainVerifyFile: name }
                    : current,
                );
                return name;
              }}
            />
          )}
          {feishu && (
            <LoginMethod
              title="飞书登录"
              description="使用飞书账号登录"
              config={feishu}
              enabledKey="feishuEnabled"
              summary={feishu.feishuAppId}
              fields={[
                ["feishuAppId", "App ID"],
                ["feishuAppSecret", "App Secret", "password"],
                ["redirectUri", "登录成功跳转 URL"],
              ]}
              onSave={async (next) => {
                await save("feishu", async () =>
                  setFeishu(await updateFeishuConfig(next)),
                );
              }}
            />
          )}
          {dingtalk && (
            <LoginMethod
              title="钉钉登录"
              description="使用钉钉账号登录"
              config={dingtalk}
              enabledKey="dingtalkEnabled"
              summary={dingtalk.dingtalkAppId}
              fields={[
                ["dingtalkAppId", "AppKey"],
                ["dingtalkAppSecret", "AppSecret", "password"],
                ["redirectUri", "登录成功跳转 URL"],
              ]}
              onSave={async (next) => {
                await save("dingtalk", async () =>
                  setDingtalk(await updateDingtalkConfig(next)),
                );
              }}
            />
          )}
        </Section>
        <AgentAdvancedSettingsPanel />
      </div>
      <AdminConfigModal
        isOpen={modal === "admin"}
        onClose={() => setModal(null)}
        isSaving={saving === "admin"}
        saveError={modalError}
        username={admin.username}
        onSave={(payload) =>
          modalSave("admin", () => updateAdminPassword(payload))
        }
      />
      <AliyunConfigModal
        isOpen={modal === "credential"}
        onClose={() => setModal(null)}
        isSaving={saving === "credential"}
        saveError={modalError}
        initialValue={credentials}
        onSave={(payload) =>
          modalSave("credential", async () => {
            await updateAliyunConfig(payload);
            setCredentials(await fetchCredentials());
          })
        }
      />
    </div>
  );
};

const Section: React.FC<
  React.PropsWithChildren<{ title: string; action?: React.ReactNode }>
> = ({ title, action, children }) => (
  <section className="rounded-lg border border-gray-200 bg-white p-6">
    <div className="mb-4 flex items-center justify-between gap-4">
      <h3 className="text-lg font-semibold text-gray-900">{title}</h3>
      {action}
    </div>
    <div className="space-y-4">{children}</div>
  </section>
);
const Info: React.FC<{
  label: string;
  value?: string | null;
  hint?: string;
}> = ({ label, value, hint }) => (
  <div className="min-w-0">
    <dt className="mb-1 text-sm font-medium text-gray-900">{label}</dt>
    <dd>
      <p className="min-h-10 break-all rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-sm text-gray-900">
        {value || "未配置"}
      </p>
      {hint && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
    </dd>
  </div>
);
const Switch: React.FC<{
  label: string;
  checked: boolean;
  disabled?: boolean;
  onChange: (checked: boolean) => void;
}> = ({ label, checked, disabled, onChange }) => (
  <button
    type="button"
    role="switch"
    aria-label={label}
    aria-checked={checked}
    disabled={disabled}
    onClick={() => onChange(!checked)}
    className={`relative h-5 w-9 shrink-0 rounded-full transition-colors disabled:opacity-50 ${checked ? "bg-[linear-gradient(90deg,#416EF5_0%,#707CFF_100%)]" : "bg-gray-200"}`}
  >
    <span
      className={`absolute top-0.5 h-4 w-4 rounded-full bg-white shadow-sm transition-all ${checked ? "left-[18px]" : "left-0.5"}`}
    />
  </button>
);

type Field<T> = [keyof T, string, string?];
function LoginMethod<T extends object>({
  title,
  description,
  config,
  enabledKey,
  summary,
  fields,
  onSave,
  uploadFile,
}: {
  title: string;
  description: string;
  config: T;
  enabledKey: keyof T;
  summary?: string;
  fields: Field<T>[];
  onSave: (config: T) => Promise<void>;
  uploadFile?: (file: File) => Promise<string>;
}) {
  const [draft, setDraft] = useState<T | null>(null);
  const [busy, setBusy] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const enabled = Boolean(config[enabledKey]);
  const edit = () => {
    setError(null);
    setDraft({ ...config, [enabledKey]: true });
  };
  const persist = async (next: T, close: boolean) => {
    setBusy(true);
    setError(null);
    try {
      await onSave(next);
      if (close) setDraft(null);
    } catch (caught) {
      const message = caught instanceof Error ? caught.message : "保存失败";
      setError(message);
      if (!close) toast.error(message);
    } finally {
      setBusy(false);
    }
  };
  return (
    <>
      <div className="flex items-center justify-between gap-4 rounded-lg border border-gray-200 bg-gray-50 p-4">
        <div className="flex items-center gap-3">
          <Lock className="h-5 w-5 shrink-0 text-gray-700" />
          <div>
            <h4 className="text-sm font-medium text-gray-900">{title}</h4>
            <p className="mt-1 text-xs text-gray-500">
              {enabled ? summary || "已启用" : description}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            disabled={busy}
            onClick={edit}
            title={`编辑${title}配置`}
            aria-label={`编辑${title}配置`}
            className="rounded-lg p-2 text-gray-700 hover:bg-gray-200 disabled:opacity-50"
          >
            <Pencil className="h-4 w-4" />
          </button>
          <Switch
            label={`启用${title}`}
            checked={enabled}
            disabled={busy}
            onChange={(next) => {
              if (next) edit();
              else void persist({ ...config, [enabledKey]: false }, false);
            }}
          />
        </div>
      </div>
      {draft && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label={`配置${title}`}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
        >
          <form
            className="flex max-h-[85vh] w-full max-w-2xl flex-col rounded-xl bg-white shadow-xl"
            onSubmit={(event) => {
              event.preventDefault();
              void persist(draft, true);
            }}
          >
            <div className="flex items-center justify-between border-b px-6 py-4">
              <h3 className="text-lg font-semibold">配置{title}</h3>
              <button
                type="button"
                disabled={busy || uploading}
                aria-label="关闭配置"
                onClick={() => setDraft(null)}
              >
                <X className="h-5 w-5 text-gray-500" />
              </button>
            </div>
            <div className="space-y-4 overflow-auto p-6">
              {fields.map(([key, label, type]) => (
                <label
                  key={String(key)}
                  className="block text-sm text-gray-700"
                >
                  {label}
                  <input
                    type={type || "text"}
                    value={String(draft[key] ?? "")}
                    onChange={(event) =>
                      setDraft({ ...draft, [key]: event.target.value })
                    }
                    className="mt-2 h-10 w-full rounded-md border border-gray-300 px-3 outline-none focus:border-gray-500"
                  />
                </label>
              ))}
              {uploadFile && (
                <label className="block text-sm text-gray-700">
                  可信域名校验文件
                  {"trustedDomainVerifyFile" in draft &&
                  draft.trustedDomainVerifyFile
                    ? `：${draft.trustedDomainVerifyFile}`
                    : ""}
                  <input
                    type="file"
                    accept=".txt"
                    disabled={busy || uploading}
                    className="mt-2 block text-xs"
                    onChange={(event) => {
                      const file = event.target.files?.[0];
                      if (!file) return;
                      setUploading(true);
                      setError(null);
                      void uploadFile(file)
                        .then((name) =>
                          setDraft((current) =>
                            current
                              ? { ...current, trustedDomainVerifyFile: name }
                              : current,
                          ),
                        )
                        .catch((reason) =>
                          setError(
                            reason instanceof Error
                              ? reason.message
                              : "上传失败",
                          ),
                        )
                        .finally(() => setUploading(false));
                    }}
                  />
                </label>
              )}
              {error && (
                <p role="alert" className="text-sm text-red-600">
                  {error}
                </p>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t px-6 py-4">
              <Button
                type="button"
                variant="outline"
                disabled={busy || uploading}
                onClick={() => setDraft(null)}
              >
                取消
              </Button>
              <Button type="submit" disabled={busy || uploading}>
                {busy ? "保存中..." : uploading ? "上传中..." : "保存并启用"}
              </Button>
            </div>
          </form>
        </div>
      )}
    </>
  );
}
export default SettingsPage;
