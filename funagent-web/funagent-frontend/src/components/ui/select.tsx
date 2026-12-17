import React, { useState, useRef, useEffect } from "react";
import { ChevronDown, Check } from "lucide-react";

export interface SelectOption {
  value: string;
  /** 主文案（如名称） */
  label: string;
  /** 次要说明（如描述），展示为较小、较淡的字号 */
  description?: string;
}

interface SelectProps {
  value?: string;
  defaultValue?: string;
  onValueChange?: (value: string) => void;
  placeholder?: string;
  options: SelectOption[];
  disabled?: boolean;
  className?: string;
}

export const Select: React.FC<SelectProps> = ({
  value: controlledValue,
  defaultValue,
  onValueChange,
  placeholder = "请选择",
  options,
  disabled = false,
  className = "",
}) => {
  const [isOpen, setIsOpen] = useState(false);
  const [internalValue, setInternalValue] = useState(defaultValue || "");
  const selectRef = useRef<HTMLDivElement>(null);

  const value = controlledValue !== undefined ? controlledValue : internalValue;

  const selectedOption = options.find((opt) => opt.value === value);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (
        selectRef.current &&
        !selectRef.current.contains(event.target as Node)
      ) {
        setIsOpen(false);
      }
    };

    if (isOpen) {
      document.addEventListener("mousedown", handleClickOutside);
    }

    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
    };
  }, [isOpen]);

  const handleSelect = (optionValue: string) => {
    if (controlledValue === undefined) {
      setInternalValue(optionValue);
    }
    onValueChange?.(optionValue);
    setIsOpen(false);
  };

  return (
    <div ref={selectRef} className={`relative ${className}`}>
      <button
        type="button"
        onClick={() => !disabled && setIsOpen(!isOpen)}
        disabled={disabled}
        className="w-full px-4 py-2 text-sm text-left bg-white border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 flex items-center justify-between gap-2 transition-colors hover:border-gray-400 disabled:opacity-50 disabled:cursor-not-allowed"
      >
        <span
          className={`min-w-0 flex-1 truncate ${
            selectedOption ? "text-gray-900" : "text-gray-500"
          }`}
        >
          {selectedOption ? selectedOption.label : placeholder}
        </span>
        <ChevronDown
          className={`w-4 h-4 shrink-0 text-gray-500 transition-transform ${
            isOpen ? "rotate-180" : ""
          }`}
        />
      </button>

      {isOpen && (
        <div className="absolute z-50 w-full mt-1 bg-white border border-gray-200 rounded-lg shadow-lg max-h-60 overflow-y-auto">
          {options.map((option) => (
            <button
              key={option.value}
              type="button"
              onClick={() => handleSelect(option.value)}
              className={`w-full px-4 py-2 text-sm text-left hover:bg-gray-50 transition-colors flex justify-between gap-2 ${
                option.description ? "items-start" : "items-center"
              } ${
                option.value === value
                  ? "bg-blue-50"
                  : ""
              }`}
            >
              <div className="min-w-0 flex-1 text-left">
                <div
                  className={
                    option.value === value
                      ? "font-medium text-blue-900"
                      : "font-medium text-gray-900"
                  }
                >
                  {option.label}
                </div>
                {option.description ? (
                  <div
                    className={`text-xs mt-0.5 line-clamp-2 ${
                      option.value === value
                        ? "text-blue-800/80"
                        : "text-gray-500"
                    }`}
                  >
                    {option.description}
                  </div>
                ) : null}
              </div>
              {option.value === value && (
                <Check className="w-4 h-4 shrink-0 text-blue-600 mt-0.5" />
              )}
            </button>
          ))}
        </div>
      )}
    </div>
  );
};

export const SelectTrigger: React.FC<{
  children: React.ReactNode;
  className?: string;
}> = ({ children, className }) => <div className={className}>{children}</div>;

export const SelectValue: React.FC<{ placeholder?: string }> = ({
  placeholder,
}) => <span>{placeholder}</span>;

export const SelectContent: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => <div>{children}</div>;

export const SelectItem: React.FC<{
  value: string;
  children: React.ReactNode;
}> = ({ children }) => <div>{children}</div>;
