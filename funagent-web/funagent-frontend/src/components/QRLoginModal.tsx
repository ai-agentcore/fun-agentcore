import React, { useState, useEffect } from "react";
import { X, QrCode, RefreshCw, Smartphone } from "lucide-react";
import { Button } from "./ui/button";

interface QRLoginModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const QRLoginModal: React.FC<QRLoginModalProps> = ({
  isOpen,
  onClose,
}) => {
  const [qrCodeData, setQrCodeData] = useState("");
  const [qrCodeStatus, setQrCodeStatus] = useState<
    "active" | "expired" | "scanned"
  >("active");
  const [countdown, setCountdown] = useState(120);

  const generateQRCode = () => {
    const token = Math.random().toString(36).substring(2, 15);
    const qrData = `funagent://login?token=${token}&timestamp=${Date.now()}`;
    setQrCodeData(qrData);
    setQrCodeStatus("active");
    setCountdown(120);
  };

  useEffect(() => {
    if (isOpen && !qrCodeData) {
      generateQRCode();
    }
  }, [isOpen, qrCodeData]);

  useEffect(() => {
    if (isOpen && qrCodeStatus === "active" && countdown > 0) {
      const timer = setInterval(() => {
        setCountdown((prev) => {
          if (prev <= 1) {
            setQrCodeStatus("expired");
            return 0;
          }
          return prev - 1;
        });
      }, 1000);
      return () => clearInterval(timer);
    }
  }, [isOpen, qrCodeStatus, countdown]);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-white rounded-lg shadow-xl w-full max-w-md mx-4">
        <div className="flex items-center justify-between px-6 py-4 border-b border-gray-200">
          <h2 className="text-lg font-semibold text-gray-900">扫码登录</h2>
          <button
            onClick={onClose}
            className="p-1 hover:bg-gray-100 rounded-lg transition-colors"
          >
            <X className="w-5 h-5 text-gray-500" />
          </button>
        </div>

        <div className="p-6">
          <div className="flex flex-col items-center space-y-4">
            <div className="relative">
              <div
                className={`w-64 h-64 bg-white border-2 rounded-lg flex items-center justify-center ${
                  qrCodeStatus === "active"
                    ? "border-gray-900"
                    : "border-gray-300"
                }`}
              >
                {qrCodeStatus === "active" && qrCodeData && (
                  <div className="w-full h-full p-4 flex items-center justify-center">
                    <svg viewBox="0 0 100 100" className="w-full h-full">
                      <rect width="100" height="100" fill="white" />
                      <g fill="black">
                        <rect x="10" y="10" width="5" height="5" />
                        <rect x="20" y="10" width="5" height="5" />
                        <rect x="30" y="10" width="5" height="5" />
                        <rect x="10" y="20" width="5" height="5" />
                        <rect x="30" y="20" width="5" height="5" />
                        <rect x="10" y="30" width="5" height="5" />
                        <rect x="20" y="30" width="5" height="5" />
                        <rect x="30" y="30" width="5" height="5" />
                        <rect x="65" y="10" width="5" height="5" />
                        <rect x="75" y="10" width="5" height="5" />
                        <rect x="85" y="10" width="5" height="5" />
                        <rect x="65" y="20" width="5" height="5" />
                        <rect x="85" y="20" width="5" height="5" />
                        <rect x="65" y="30" width="5" height="5" />
                        <rect x="75" y="30" width="5" height="5" />
                        <rect x="85" y="30" width="5" height="5" />
                        <rect x="10" y="65" width="5" height="5" />
                        <rect x="20" y="65" width="5" height="5" />
                        <rect x="30" y="65" width="5" height="5" />
                        <rect x="10" y="75" width="5" height="5" />
                        <rect x="30" y="75" width="5" height="5" />
                        <rect x="10" y="85" width="5" height="5" />
                        <rect x="20" y="85" width="5" height="5" />
                        <rect x="30" y="85" width="5" height="5" />
                        <rect x="45" y="45" width="10" height="10" />
                        <rect x="50" y="20" width="5" height="5" />
                        <rect x="55" y="25" width="5" height="5" />
                        <rect x="45" y="60" width="5" height="5" />
                        <rect x="60" y="50" width="5" height="5" />
                        <rect x="70" y="65" width="5" height="5" />
                        <rect x="80" y="70" width="5" height="5" />
                      </g>
                    </svg>
                  </div>
                )}
                {qrCodeStatus === "expired" && (
                  <div className="flex flex-col items-center space-y-3">
                    <div className="w-16 h-16 rounded-full bg-gray-100 flex items-center justify-center">
                      <RefreshCw className="w-8 h-8 text-gray-400" />
                    </div>
                    <p className="text-sm text-gray-500">二维码已过期</p>
                  </div>
                )}
                {qrCodeStatus === "scanned" && (
                  <div className="flex flex-col items-center space-y-3">
                    <div className="w-16 h-16 rounded-full bg-gray-900 flex items-center justify-center">
                      <Smartphone className="w-8 h-8 text-white" />
                    </div>
                    <p className="text-sm text-gray-900 font-medium">
                      扫描成功
                    </p>
                    <p className="text-xs text-gray-500">请在手机上确认登录</p>
                  </div>
                )}
              </div>
              {qrCodeStatus === "active" && (
                <div className="absolute -bottom-2 left-1/2 -translate-x-1/2 px-3 py-1 bg-gray-900 text-white text-xs rounded-full">
                  {Math.floor(countdown / 60)}:
                  {(countdown % 60).toString().padStart(2, "0")}
                </div>
              )}
            </div>

            {qrCodeStatus === "expired" && (
              <Button
                onClick={generateQRCode}
                variant="outline"
                className="flex items-center space-x-2"
              >
                <RefreshCw className="w-4 h-4" />
                <span>刷新二维码</span>
              </Button>
            )}

            <div className="bg-gray-50 rounded-lg p-4 w-full">
              <div className="flex items-start space-x-3">
                <Smartphone className="w-5 h-5 text-gray-700 mt-0.5 flex-shrink-0" />
                <div className="flex-1 text-xs text-gray-700 space-y-1">
                  <p className="font-medium">使用步骤：</p>
                  <ol className="list-decimal list-inside space-y-1">
                    <li>打开 FunAgent 手机客户端</li>
                    <li>点击右上角扫一扫图标</li>
                    <li>扫描此二维码</li>
                    <li>在手机上确认登录授权</li>
                  </ol>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
