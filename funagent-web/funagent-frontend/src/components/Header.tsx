import React, { useState, useEffect } from "react";
import {
  Search,
  Menu,
  MessageSquare,
  User,
  Sparkles,
  X,
  Zap,
  QrCode,
} from "lucide-react";
import { Input } from "./ui/input";
import { Button } from "./ui/button";
import { SpaceSelector } from "./SpaceSelector";
import { Dropdown, DropdownItem, DropdownDivider } from "./ui/dropdown";
import { QRLoginModal } from "./QRLoginModal";
import html2canvas from "html2canvas";
import type { DeveloperDetailResult } from "../api/types";
import { logout } from "../api/auth";
import { useAlert } from "../contexts/AlertContext";

interface HeaderProps {
  userInfo: DeveloperDetailResult | null;
  onMenuToggle: () => void;
  onFeedbackOpen: (screenshot: string) => void;
  onProfileOpen: () => void;
  onQRLoginOpen: () => void;
}

const placeholderTexts = [
  "找一个数据分析 Agent...",
  "创建一个客服机器人...",
  "查看 API 使用文档...",
  "搜索知识库内容...",
  "生成一个营销文案 Agent...",
  "查找提示词模板...",
];

export const Header: React.FC<HeaderProps> = ({
  userInfo,
  onMenuToggle,
  onFeedbackOpen,
  onProfileOpen,
  onQRLoginOpen,
}) => {
  const displayName = userInfo?.userName ?? "";
  const avatarUrl = userInfo?.avatarUrl;
  const initial = displayName ? displayName.charAt(0) : "?";
  const [searchQuery, setSearchQuery] = useState("");
  const [placeholderIndex, setPlaceholderIndex] = useState(0);
  const [isAnimating, setIsAnimating] = useState(false);
  const { showConfirm, closeConfirm } = useAlert();

  useEffect(() => {
    const interval = setInterval(() => {
      setIsAnimating(true);
      setTimeout(() => {
        setPlaceholderIndex((prev) => (prev + 1) % placeholderTexts.length);
        setIsAnimating(false);
      }, 300);
    }, 3000);

    return () => clearInterval(interval);
  }, []);

  const handleFeedbackClick = async () => {
    try {
      const canvas = await html2canvas(document.body, {
        useCORS: true,
        allowTaint: true,
        backgroundColor: "#ffffff",
        scale: 1,
        logging: false,
      });

      const screenshotData = canvas.toDataURL("image/png");
      onFeedbackOpen(screenshotData);
    } catch (error) {
      console.error("截图失败:", error);
      onFeedbackOpen("");
    }
  };

  return (
    <header className="sticky top-0 z-50 w-full border-b bg-white/95 backdrop-blur supports-[backdrop-filter]:bg-white/60">
      <div className="flex h-16 items-center px-4 md:px-6">
        <Button
          variant="ghost"
          size="icon"
          className="md:hidden mr-2"
          onClick={onMenuToggle}
        >
          <Menu className="h-5 w-5" />
        </Button>

        <div className="flex items-center space-x-4">
          <span className="text-lg font-semibold text-foreground">
            FunAgent
          </span>
          <div className="h-6 w-px bg-border"></div>
          <SpaceSelector />
        </div>

        <div className="flex-1 flex items-center justify-center px-4 md:px-8">
          {/* <div className="relative w-full max-w-2xl">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              type="text"
              placeholder={placeholderTexts[placeholderIndex]}
              className={`pl-10 pr-20 w-full transition-opacity duration-300 ${
                isAnimating ? "opacity-50" : "opacity-100"
              }`}
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
            <div className="absolute right-3 top-1/2 transform -translate-y-1/2 flex items-center space-x-2">
              {searchQuery && (
                <button
                  onClick={() => setSearchQuery("")}
                  className="p-1 hover:bg-muted rounded transition-colors"
                >
                  <X className="h-3.5 w-3.5 text-muted-foreground" />
                </button>
              )}
              <button className="hidden sm:flex items-center justify-center w-6 h-6 bg-muted rounded hover:bg-gray-200 transition-colors">
                <Zap className="h-3.5 w-3.5 text-muted-foreground" />
              </button>
            </div>
          </div> */}
        </div>

        <div className="flex items-center space-x-2">
          {/* <Button
            variant="ghost"
            size="icon"
            onClick={handleFeedbackClick}
            title="反馈问题"
          >
            <MessageSquare className="h-5 w-5" />
          </Button> */}

          <Dropdown
            align="right"
            trigger={
              <button className="flex items-center space-x-2 p-1 hover:bg-gray-100 rounded-lg transition-colors">
                {avatarUrl ? (
                  <img
                    src={avatarUrl}
                    alt=""
                    className="w-8 h-8 rounded-full object-cover"
                  />
                ) : (
                  <div className="w-8 h-8 rounded-full bg-gradient-to-br from-blue-500 to-purple-600 flex items-center justify-center text-white font-medium text-sm">
                    {initial}
                  </div>
                )}
              </button>
            }
          >
            <div className="px-4 py-3 border-b border-gray-200">
              <div className="flex items-center space-x-3">
                {avatarUrl ? (
                  <img
                    src={avatarUrl}
                    alt=""
                    className="w-10 h-10 rounded-full object-cover"
                  />
                ) : (
                  <div className="w-10 h-10 rounded-full bg-gradient-to-br from-blue-500 to-purple-600 flex items-center justify-center text-white font-medium">
                    {initial}
                  </div>
                )}
                <div>
                  <p className="text-sm font-semibold text-gray-900">
                    {displayName || "—"}
                  </p>
                </div>
              </div>
            </div>

            <div className="py-1">
              <DropdownItem onClick={onProfileOpen}>
                <div className="flex items-center">
                  <User className="w-4 h-4 mr-2" />
                  <span>个人资料</span>
                </div>
              </DropdownItem>
              <DropdownItem onClick={onQRLoginOpen}>
                <div className="flex items-center">
                  <QrCode className="w-4 h-4 mr-2" />
                  <span>扫码登录</span>
                </div>
              </DropdownItem>
            </div>

            <DropdownDivider />

            <div className="py-1">
              <DropdownItem
                variant="danger"
                onClick={() => {
                  showConfirm({
                    title: "退出登录",
                    message: "确定要退出登录吗？",
                    confirmText: "退出",
                    cancelText: "取消",
                    type: "warning",
                    onConfirm: async () => {
                      await logout();
                      closeConfirm();
                      window.location.hash = "#/login";
                    },
                    onCancel: () => closeConfirm(),
                  });
                }}
              >
                <div className="flex items-center">
                  <svg
                    className="w-4 h-4 mr-2"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={2}
                      d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"
                    />
                  </svg>
                  <span>退出登录</span>
                </div>
              </DropdownItem>
            </div>
          </Dropdown>
        </div>
      </div>
    </header>
  );
};
