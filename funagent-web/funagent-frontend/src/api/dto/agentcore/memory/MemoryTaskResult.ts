// Generated from AgentCore GetMemoryTaskResponseBody.GetMemoryTaskResponseBodyData. Do not edit manually.

export interface MemoryTaskResult {
  error?: MemoryTaskResultError;
  memories?: Array<MemoryTaskResultMemories>;
  status?: string;
  taskId?: string;
}

export interface MemoryTaskResultError {
  code?: string;
  message?: string;
}

export interface MemoryTaskResultMemories {
  memoryId?: string;
}
