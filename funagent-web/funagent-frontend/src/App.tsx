import React, { useEffect, useState } from "react";
import {
  HashRouter,
  Navigate,
  Outlet,
  Route,
  Routes,
  useNavigate,
} from "react-router-dom";
import { getDeveloperAccount } from "./api/auth";
import type { DeveloperDetailResult } from "./api/types";
import { FeedbackModal } from "./components/FeedbackModal";
import { Header } from "./components/Header";
import { ProfileModal } from "./components/ProfileModal";
import { QRLoginModal } from "./components/QRLoginModal";
import { Sidebar } from "./components/Sidebar";
import {
  DEVELOPER_COOKIE_SESSION_MARKER,
  DEVELOPER_TOKEN_KEY,
  hasDeveloperLoginToken,
} from "./config/developerSession";
import { stripFlowShellExitFromUrl } from "./constants/shellNavigation";
import { AlertProvider } from "./contexts/AlertContext";
import {
  errorToModalOptions,
  useErrorModal,
} from "./contexts/ErrorModalContext";
import { WorkspaceProvider } from "./contexts/WorkspaceContext";
import Cli from "./pages/Cli";
import { CreateAgent } from "./pages/CreateAgent";
import { CreateMemory } from "./pages/CreateMemory";
import { CreateTool } from "./pages/CreateTool";
import { CreateKnowledgeBaseConnection } from "./pages/CreateKnowledgeBaseConnection";
import { EditTool } from "./pages/EditTool";
import { FAQ } from "./pages/FAQ";
import { History } from "./pages/History";
import { Login } from "./pages/Login";
import { KnowledgeBases } from "./pages/KnowledgeBases";
import { NativeKnowledgeBaseForm } from "./pages/NativeKnowledgeBaseForm";
import { NativeKnowledgeBaseDetail } from "./pages/NativeKnowledgeBaseDetail";
import { Memory } from "./pages/Memory";
import { MemoryDetail } from "./pages/MemoryDetail";
import { MyAgents } from "./pages/MyAgents";
import { Skills } from "./pages/Skills";
import { Square } from "./pages/Square";
import { Tools } from "./pages/Tools";

const ProtectedRoute: React.FC<{ children: React.ReactElement }> = ({
  children,
}) => (hasDeveloperLoginToken() ? children : <Navigate to="/login" replace />);

const LoggedInHomeRedirect: React.FC = () => {
  const navigate = useNavigate();
  useEffect(() => {
    navigate("/square", { replace: true });
  }, [navigate]);
  return (
    <div className="min-h-screen flex items-center justify-center bg-background text-muted-foreground text-sm">
      加载中…
    </div>
  );
};

const LoginRoute: React.FC = () =>
  hasDeveloperLoginToken() ? <LoggedInHomeRedirect /> : <Login />;

function DeveloperSessionBootstrap({
  children,
}: {
  children: React.ReactNode;
}) {
  const [ready, setReady] = useState(false);

  useEffect(() => {
    stripFlowShellExitFromUrl();
  }, []);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      if (hasDeveloperLoginToken()) {
        if (!cancelled) setReady(true);
        return;
      }
      try {
        const res = await getDeveloperAccount();
        if (!cancelled && res?.code === "200" && res?.data) {
          localStorage.setItem(
            DEVELOPER_TOKEN_KEY,
            DEVELOPER_COOKIE_SESSION_MARKER,
          );
        }
      } catch {
        // 没有有效会话时由登录路由处理。
      } finally {
        if (!cancelled) setReady(true);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  if (!ready) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background text-muted-foreground text-sm">
        加载中…
      </div>
    );
  }
  return <>{children}</>;
}

function useSsoCallbackHash() {
  useEffect(() => {
    const hash = window.location.hash.replace(/^#/, "");
    if (!hash.includes("access_token=")) return;
    const match = hash.match(/access_token=([^&]*)/);
    const token = match ? decodeURIComponent(match[1].trim()) : null;
    if (token) {
      localStorage.setItem(DEVELOPER_TOKEN_KEY, token);
      window.location.hash = "#/";
    }
  }, []);
}

const DeveloperAppShell: React.FC = () => {
  const { showError } = useErrorModal();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [feedbackOpen, setFeedbackOpen] = useState(false);
  const [screenshot, setScreenshot] = useState("");
  const [profileOpen, setProfileOpen] = useState(false);
  const [qrLoginOpen, setQrLoginOpen] = useState(false);
  const [userInfo, setUserInfo] = useState<DeveloperDetailResult | null>(null);

  useEffect(() => {
    getDeveloperAccount()
      .then((res) => setUserInfo(res?.data ?? null))
      .catch((error) => {
        setUserInfo(null);
        const options = errorToModalOptions(error);
        if (options) showError(options);
      });
  }, [showError]);

  return (
    <WorkspaceProvider>
      <div className="min-h-screen bg-background">
        <Header
          userInfo={userInfo}
          onMenuToggle={() => setSidebarOpen((open) => !open)}
          onFeedbackOpen={(value) => {
            setScreenshot(value);
            setFeedbackOpen(true);
          }}
          onProfileOpen={() => setProfileOpen(true)}
          onQRLoginOpen={() => setQrLoginOpen(true)}
        />
        <div className="flex">
          <Sidebar isOpen={sidebarOpen} onClose={() => setSidebarOpen(false)} />
          <main className="flex-1 md:ml-52 h-[calc(100vh-4rem)]">
            <Outlet />
          </main>
        </div>
        <FeedbackModal
          isOpen={feedbackOpen}
          onClose={() => setFeedbackOpen(false)}
          screenshot={screenshot}
        />
        <ProfileModal
          isOpen={profileOpen}
          onClose={() => setProfileOpen(false)}
          userInfo={userInfo}
        />
        <QRLoginModal
          isOpen={qrLoginOpen}
          onClose={() => setQrLoginOpen(false)}
        />
      </div>
    </WorkspaceProvider>
  );
};

const AppRoutes: React.FC = () => {
  useSsoCallbackHash();
  return (
    <Routes>
      <Route path="/login" element={<LoginRoute />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <DeveloperAppShell />
          </ProtectedRoute>
        }
      >
        <Route index element={<LoggedInHomeRedirect />} />
        <Route path="square" element={<Square />} />
        <Route path="history" element={<History />} />
        <Route path="my-agents" element={<MyAgents />} />
        <Route path="create-agent" element={<CreateAgent />} />
        <Route path="knowledge-bases" element={<KnowledgeBases />} />
        <Route
          path="knowledge-bases/native/create"
          element={<NativeKnowledgeBaseForm />}
        />
        <Route
          path="knowledge-bases/native/:knowledgeBaseId"
          element={<NativeKnowledgeBaseDetail />}
        />
        <Route
          path="knowledge-bases/native/:knowledgeBaseId/edit"
          element={<NativeKnowledgeBaseForm />}
        />
        <Route
          path="knowledge-bases/create"
          element={<CreateKnowledgeBaseConnection />}
        />
        <Route path="memory" element={<Memory />} />
        <Route path="memory/create" element={<CreateMemory />} />
        <Route path="memory/:id" element={<MemoryDetail />} />
        <Route path="tools" element={<Tools />} />
        <Route path="tools/create" element={<CreateTool />} />
        <Route path="tools/:mcpServerId/edit" element={<EditTool />} />
        <Route path="skills" element={<Skills />} />
        <Route path="cli" element={<Cli />} />
        <Route path="faq" element={<FAQ />} />
        <Route path="*" element={<Navigate to="/square" replace />} />
      </Route>
    </Routes>
  );
};

const App: React.FC = () => (
  <HashRouter>
    <AlertProvider>
      <DeveloperSessionBootstrap>
        <AppRoutes />
      </DeveloperSessionBootstrap>
    </AlertProvider>
  </HashRouter>
);

export default App;
