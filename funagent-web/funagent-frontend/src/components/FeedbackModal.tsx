import React, { useState, useEffect } from "react";
import { X } from "lucide-react";
import { Button } from "./ui/button";
import { Input } from "./ui/input";
import { useAlert } from "../contexts/AlertContext";
import { useErrorModal } from "../contexts/ErrorModalContext";

interface FeedbackModalProps {
  isOpen: boolean;
  onClose: () => void;
  screenshot: string;
}

export const FeedbackModal: React.FC<FeedbackModalProps> = ({
  isOpen,
  onClose,
  screenshot,
}) => {
  const { showSuccess } = useAlert();
  const { showError } = useErrorModal();
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [contact, setContact] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (isOpen) {
      setTitle("");
      setDescription("");
      setContact("");
    }
  }, [isOpen]);

  const handleSubmit = async () => {
    if (!title.trim() || !description.trim()) {
      showError({ message: "请填写标题和描述" });
      return;
    }

    setIsSubmitting(true);

    try {
      console.log("提交反馈:", {
        title,
        description,
        contact,
        screenshot,
      });

      await new Promise((resolve) => setTimeout(resolve, 1000));

      showSuccess("反馈提交成功，感谢您的反馈！");
      onClose();
    } catch (error) {
      console.error("提交反馈失败:", error);
      showError({ message: "提交失败，请稍后重试" });
    } finally {
      setIsSubmitting(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="absolute inset-0 bg-black/50" onClick={onClose}></div>
      <div className="relative bg-white rounded-lg shadow-xl w-full max-w-2xl mx-4 max-h-[90vh] overflow-hidden flex flex-col">
        <div className="flex items-center justify-between px-6 py-4 border-b border-gray-200">
          <h2 className="text-lg font-semibold text-gray-900">提交反馈</h2>
          <button
            onClick={onClose}
            className="p-1 hover:bg-gray-100 rounded-lg transition-colors"
          >
            <X className="w-5 h-5 text-gray-500" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              标题 <span className="text-red-500">*</span>
            </label>
            <Input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="请简要描述问题或建议"
              className="w-full"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              详细描述 <span className="text-red-500">*</span>
            </label>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="请详细描述您遇到的问题或建议..."
              className="w-full min-h-[120px] px-3 py-2 text-sm border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 resize-none"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              联系方式
            </label>
            <Input
              value={contact}
              onChange={(e) => setContact(e.target.value)}
              placeholder="邮箱或钉钉号（选填）"
              className="w-full"
            />
            <p className="text-xs text-gray-500 mt-1">
              留下联系方式，我们会及时回复您
            </p>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              页面截图
            </label>
            <div className="border border-gray-200 rounded-lg overflow-hidden">
              <img src={screenshot} alt="页面截图" className="w-full h-auto" />
            </div>
            <p className="text-xs text-gray-500 mt-1">已自动捕获当前页面截图</p>
          </div>
        </div>

        <div className="flex items-center justify-end space-x-3 px-6 py-4 border-t border-gray-200 bg-gray-50">
          <Button onClick={onClose} variant="outline" disabled={isSubmitting}>
            取消
          </Button>
          <Button
            onClick={handleSubmit}
            disabled={isSubmitting}
            className="bg-blue-600 hover:bg-blue-700 text-white"
          >
            {isSubmitting ? "提交中..." : "提交反馈"}
          </Button>
        </div>
      </div>
    </div>
  );
};
