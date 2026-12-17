import React, { useState } from "react";
import { ChevronDown, ChevronUp } from "lucide-react";

export const FAQ: React.FC = () => {
  const [openIndex, setOpenIndex] = useState<number | null>(0);

  const faqs = [
    {
      question: "FunAgent 是什么？",
      answer:
        "FunAgent 是一个强大而有趣的 AI Agent 平台，帮助开发者快速构建智能应用。它提供了简单易用的 API 接口，支持多种应用场景，包括内容生成、数据分析、自动化任务等。",
    },
    {
      question: "如何获取 API Key？",
      answer:
        '你可以在控制台的"设置"页面中生成 API Key。每个账户可以创建多个 API Key，建议为不同的应用使用不同的 Key，以便更好地管理和监控使用情况。',
    },
    {
      question: "API 有调用次数限制吗？",
      answer:
        "是的，不同的订阅计划有不同的调用次数限制。免费计划每月提供 1000 次调用，专业版提供 10000 次，企业版可以根据需求定制。超出限制后可以升级计划或购买额外的调用次数。",
    },
    {
      question: "支持哪些编程语言？",
      answer:
        "FunAgent 提供了 RESTful API，可以在任何支持 HTTP 请求的编程语言中使用。我们还提供了官方 SDK，目前支持 JavaScript/TypeScript、Python、Java 和 Go。",
    },
    {
      question: "数据安全如何保障？",
      answer:
        "我们非常重视数据安全。所有数据传输都使用 HTTPS 加密，API Key 采用加密存储，我们不会保存或分享你的敏感数据。企业版还提供私有部署选项，让你完全掌控数据。",
    },
    {
      question: "如何获得技术支持？",
      answer:
        "我们提供多种技术支持渠道：1) 查看在线文档和示例代码；2) 在社区论坛提问；3) 发送邮件到 support@funagent.com；4) 企业版用户可以获得专属技术支持和 SLA 保障。",
    },
    {
      question: "可以申请试用吗？",
      answer:
        "当然可以！我们为所有新用户提供 14 天的专业版免费试用，无需信用卡。试用期间可以体验所有专业版功能，试用结束后可以选择继续订阅或降级到免费计划。",
    },
    {
      question: "如何升级订阅计划？",
      answer:
        '你可以随时在控制台的"订阅管理"页面升级计划。升级后立即生效，费用按比例计算。如果需要降级，会在当前订阅周期结束后生效。',
    },
  ];

  const toggleFAQ = (index: number) => {
    setOpenIndex(openIndex === index ? null : index);
  };

  return (
    <div className="h-[calc(100vh-8rem)] flex flex-col">
      <div className="flex items-center justify-between px-8 py-6 border-b bg-white">
        <div className="flex-1">
          <h1 className="text-3xl font-bold mb-2">常见问题</h1>
          <p className="text-muted-foreground">
            查找常见问题的答案，快速解决你的疑问
          </p>
        </div>
      </div>

      <div className="flex-1 overflow-y-auto px-8 py-6">
        <div className="max-w-4xl mx-auto">
          <div className="space-y-8">
            <div className="space-y-3">
              {faqs.map((faq, index) => (
                <div
                  key={index}
                  className="border border-gray-200 rounded-lg overflow-hidden bg-white hover:shadow-md transition-shadow"
                >
                  <button
                    className="w-full px-6 py-4 flex items-center justify-between hover:bg-gray-50 transition-colors"
                    onClick={() => toggleFAQ(index)}
                  >
                    <h3 className="text-lg font-semibold text-left">
                      {faq.question}
                    </h3>
                    {openIndex === index ? (
                      <ChevronUp className="w-5 h-5 text-gray-600 flex-shrink-0" />
                    ) : (
                      <ChevronDown className="w-5 h-5 text-gray-600 flex-shrink-0" />
                    )}
                  </button>
                  {openIndex === index && (
                    <div className="px-6 pb-4">
                      <p className="text-gray-700 leading-relaxed">
                        {faq.answer}
                      </p>
                    </div>
                  )}
                </div>
              ))}
            </div>

            <div className="bg-gray-50 border border-gray-200 rounded-lg p-6 mt-8">
              <h3 className="text-xl font-bold mb-2">还有其他问题？</h3>
              <p className="text-gray-700 mb-4">
                如果你没有找到想要的答案，欢迎联系我们的支持团队
              </p>
              <div className="flex flex-col sm:flex-row gap-3">
                <a
                  href="mailto:support@funagent.com"
                  className="inline-flex items-center justify-center rounded-lg text-sm font-medium transition-all px-4 py-2 bg-gray-900 text-white hover:bg-gray-800"
                >
                  发送邮件
                </a>
                <a
                  href="#"
                  className="inline-flex items-center justify-center rounded-lg text-sm font-medium transition-all px-4 py-2 border border-gray-300 bg-white hover:bg-gray-50"
                >
                  访问社区
                </a>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
