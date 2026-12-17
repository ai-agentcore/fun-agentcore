import React, { useState } from "react";
import { Menu, X, ChevronRight } from "lucide-react";

interface DocSection {
  id: string;
  title: string;
  subsections?: { id: string; title: string }[];
}

interface DocLayoutProps {
  title: string;
  description: string;
  sections: DocSection[];
  children: React.ReactNode;
  rightPanel?: React.ReactNode;
  headerActions?: React.ReactNode;
}

export const DocLayout: React.FC<DocLayoutProps> = ({
  title,
  description,
  sections,
  children,
  rightPanel,
  headerActions,
}) => {
  const [isTocOpen, setIsTocOpen] = useState(true);
  const [activeSection, setActiveSection] = useState<string>(
    sections[0]?.id || "",
  );

  const scrollToSection = (sectionId: string) => {
    setActiveSection(sectionId);
    const element = document.getElementById(sectionId);
    if (element) {
      element.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  };

  return (
    <div className="h-[calc(100vh-8rem)] flex flex-col">
      <div className="flex items-center justify-between px-8 py-6 border-b bg-white">
        <div className="flex-1">
          <h1 className="text-3xl font-bold mb-2">{title}</h1>
          <p className="text-muted-foreground">{description}</p>
        </div>
        {headerActions && (
          <div className="flex items-center space-x-3">{headerActions}</div>
        )}
      </div>

      <div className="flex-1 flex overflow-hidden">
        <div className="flex-1 overflow-y-auto px-8 py-6">
          <div className="max-w-4xl">{children}</div>
        </div>

        <div className="w-80 border-l bg-white flex flex-col">
          <div className="flex items-center justify-between px-4 py-3 border-b">
            <h3 className="font-semibold text-sm">目录</h3>
            <button
              onClick={() => setIsTocOpen(!isTocOpen)}
              className="p-1 hover:bg-gray-100 rounded transition-colors"
            >
              {isTocOpen ? (
                <X className="w-4 h-4" />
              ) : (
                <Menu className="w-4 h-4" />
              )}
            </button>
          </div>

          {isTocOpen && (
            <div className="flex-1 overflow-y-auto p-4">
              <nav className="space-y-1">
                {sections.map((section) => (
                  <div key={section.id}>
                    <button
                      onClick={() => scrollToSection(section.id)}
                      className={`w-full text-left px-3 py-2 text-sm rounded-lg transition-colors ${
                        activeSection === section.id
                          ? "bg-blue-50 text-blue-700 font-medium"
                          : "text-gray-700 hover:bg-gray-100"
                      }`}
                    >
                      {section.title}
                    </button>
                    {section.subsections && (
                      <div className="ml-4 mt-1 space-y-1">
                        {section.subsections.map((sub) => (
                          <button
                            key={sub.id}
                            onClick={() => scrollToSection(sub.id)}
                            className={`w-full text-left px-3 py-1.5 text-xs rounded-lg transition-colors flex items-center ${
                              activeSection === sub.id
                                ? "bg-blue-50 text-blue-600"
                                : "text-gray-600 hover:bg-gray-50"
                            }`}
                          >
                            <ChevronRight className="w-3 h-3 mr-1" />
                            {sub.title}
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </nav>
            </div>
          )}

          {rightPanel && <div className="border-t">{rightPanel}</div>}
        </div>
      </div>
    </div>
  );
};
