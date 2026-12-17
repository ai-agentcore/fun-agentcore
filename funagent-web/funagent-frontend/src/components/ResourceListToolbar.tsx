import React from "react";
import { Plus, RotateCw, Search } from "lucide-react";
import { Button } from "./ui/button";

interface ResourceListToolbarProps {
  searchValue: string;
  onSearchChange: (value: string) => void;
  searchPlaceholder: string;
  onRefresh: () => void;
  refreshing?: boolean;
  disabled?: boolean;
  createAction?: { label: string; onClick: () => void };
}

export const ResourceListToolbar: React.FC<ResourceListToolbarProps> = ({
  searchValue,
  onSearchChange,
  searchPlaceholder,
  onRefresh,
  refreshing = false,
  disabled = false,
  createAction,
}) => (
  <div className="mb-4 flex shrink-0 flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
    <div className="relative w-full sm:max-w-[420px]">
      <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
      <input
        type="search"
        value={searchValue}
        onChange={(event) => onSearchChange(event.target.value)}
        placeholder={searchPlaceholder}
        aria-label={searchPlaceholder}
        className="h-9 w-full rounded-lg border border-gray-200 bg-white pl-9 pr-3 text-sm text-gray-900 outline-none transition-colors placeholder:text-muted-foreground focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
      />
    </div>
    <div className="flex shrink-0 items-center gap-2">
      <Button
        type="button"
        variant="outline"
        size="sm"
        className="h-9 rounded-lg border-gray-200 bg-white px-3 text-gray-700 hover:bg-gray-50"
        onClick={onRefresh}
        disabled={disabled || refreshing}
        aria-label="刷新"
        aria-busy={refreshing}
        title="刷新"
      >
        <RotateCw
          className={`mr-1.5 h-4 w-4 ${refreshing ? "animate-spin" : ""}`}
        />
        刷新
      </Button>
      {createAction && (
        <Button
          type="button"
          size="sm"
          className="h-9 rounded-lg bg-gray-900 px-3 text-white hover:bg-gray-800"
          disabled={disabled}
          onClick={createAction.onClick}
        >
          <Plus className="mr-1.5 h-4 w-4" />
          {createAction.label}
        </Button>
      )}
    </div>
  </div>
);
