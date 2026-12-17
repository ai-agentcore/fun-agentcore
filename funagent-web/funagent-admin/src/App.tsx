import React from "react";
import { HashRouter, Routes, Route, Navigate } from "react-router-dom";
import { Toaster } from "sonner";
import { ErrorModalProvider } from "./contexts/ErrorModalContext";
import LoginPage from "./pages/LoginPage";
import DashboardLayout from "./components/DashboardLayout";
import OverviewPage from "./pages/OverviewPage";
import PermissionPage from "./pages/PermissionPage";
import SettingsPage from "./pages/SettingsPage";
import ApiKeyPage from "./pages/ApiKeyPage";
import CliToolPage from "./pages/CliToolPage";

const hasLoginToken = (): boolean =>
  Boolean(localStorage.getItem("admin_token"));

const ProtectedRoute: React.FC<{ children: React.ReactElement }> = ({
  children,
}) => {
  if (!hasLoginToken()) {
    return <Navigate to="/login" replace />;
  }
  return children;
};

const LoginRoute: React.FC = () => {
  if (hasLoginToken()) {
    return <Navigate to="/overview" replace />;
  }
  return <LoginPage />;
};

const App: React.FC = () => {
  return (
    <ErrorModalProvider>
      <Toaster position="top-center" richColors closeButton />
      <HashRouter>
        <Routes>
          <Route path="/login" element={<LoginRoute />} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <DashboardLayout />
              </ProtectedRoute>
            }
          >
            <Route index element={<Navigate to="/overview" replace />} />
            <Route path="overview" element={<OverviewPage />} />
            <Route path="permission" element={<PermissionPage />} />
            <Route path="settings" element={<SettingsPage />} />
            <Route path="api-keys" element={<ApiKeyPage />} />
            <Route path="cli" element={<CliToolPage />} />
          </Route>
        </Routes>
      </HashRouter>
    </ErrorModalProvider>
  );
};

export default App;
