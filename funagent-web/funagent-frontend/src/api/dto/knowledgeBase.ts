// Generated from FunAgent knowledge-base DTOs. Do not edit manually.

export interface BeginAssetUploadParam {
  assetId?: string;
  overwrite?: boolean;
  fileName?: string;
  contentType?: string;
  metadata?: Array<BeginAssetUploadParamMetadataItem>;
  sourceUri?: string;
  sourceETag?: string;
  sourceModifiedTime?: number;
  chunkConfiguration?: BeginAssetUploadParamChunkConfiguration;
}

export interface BeginAssetUploadParamMetadataItem {
  key?: string;
  value?: string;
}

export interface BeginAssetUploadParamChunkConfiguration {
  strategy?: string;
  separator?: string;
  maxChunkSize?: number;
  preprocessRules?: BeginAssetUploadParamChunkConfigurationPreprocessRules;
  overlapSize?: number;
  headingLevel?: number;
}

export interface BeginAssetUploadParamChunkConfigurationPreprocessRules {
  replaceConsecutiveWhitespace?: boolean;
  removeUrlsAndEmails?: boolean;
}

export interface CompleteAssetUploadParam {
  uploadId?: string;
}

export interface CreateKnowledgeBaseParam {
  name?: string;
  description?: string;
  metadataSchema?: Array<CreateKnowledgeBaseParamMetadataSchemaItem>;
  embeddingModel?: string;
  embeddingDimension?: number;
  chunkConfiguration?: CreateKnowledgeBaseParamChunkConfiguration;
  searchConfiguration?: CreateKnowledgeBaseParamSearchConfiguration;
}

export interface CreateKnowledgeBaseParamMetadataSchemaItem {
  name?: string;
  type?: string;
  valueMode?: string;
  value?: string;
}

export interface CreateKnowledgeBaseParamChunkConfiguration {
  strategy?: string;
  separator?: string;
  maxChunkSize?: number;
  preprocessRules?: CreateKnowledgeBaseParamChunkConfigurationPreprocessRules;
  overlapSize?: number;
  headingLevel?: number;
}

export interface CreateKnowledgeBaseParamChunkConfigurationPreprocessRules {
  replaceConsecutiveWhitespace?: boolean;
  removeUrlsAndEmails?: boolean;
}

export interface CreateKnowledgeBaseParamSearchConfiguration {
  mode?: string;
  topK?: number;
  rankAlgorithm?: string;
  rrfK?: number;
  vectorWeight?: number;
  rerankEnabled?: boolean;
  rerankModel?: string;
}

export interface ListAssetsParam {
  fileNamePrefix?: string;
  status?: string;
  maxResults?: number;
  nextToken?: string;
}

export interface ListChunksParam {
  assetId?: string;
  keyword?: string;
  enabled?: boolean;
  maxResults?: number;
  nextToken?: string;
}

export interface ListKnowledgeBasesParam {
  maxResults?: number;
  nextToken?: string;
}

export interface SearchKnowledgeBaseParam {
  query?: string;
  mode?: string;
  topK?: number;
  metadataFilter?: string;
  rerank?: boolean;
  rrfK?: number;
  rankAlgorithm?: string;
  vectorWeight?: number;
  rerankModel?: string;
}

export interface UpdateAssetParam {
  name?: string;
  enabled?: boolean;
  metadata?: Array<UpdateAssetParamMetadataItem>;
  chunkConfiguration?: UpdateAssetParamChunkConfiguration;
}

export interface UpdateAssetParamMetadataItem {
  key?: string;
  value?: string;
}

export interface UpdateAssetParamChunkConfiguration {
  strategy?: string;
  separator?: string;
  maxChunkSize?: number;
  preprocessRules?: UpdateAssetParamChunkConfigurationPreprocessRules;
  overlapSize?: number;
  headingLevel?: number;
}

export interface UpdateAssetParamChunkConfigurationPreprocessRules {
  replaceConsecutiveWhitespace?: boolean;
  removeUrlsAndEmails?: boolean;
}

export interface UpdateChunkParam {
  chunkToken?: string;
  content?: string;
  enabled?: boolean;
}

export interface UpdateChunksParam {
  chunks?: Array<UpdateChunksParamChunksItem>;
}

export interface UpdateChunksParamChunksItem {
  chunkSeq?: number;
  chunkToken?: string;
  enabled?: boolean;
}

export interface UpdateKnowledgeBaseParam {
  name?: string;
  description?: string | null;
  chunkConfiguration?: UpdateKnowledgeBaseParamChunkConfiguration;
  searchConfiguration?: UpdateKnowledgeBaseParamSearchConfiguration;
}

export interface UpdateKnowledgeBaseParamChunkConfiguration {
  strategy?: string;
  separator?: string;
  maxChunkSize?: number;
  preprocessRules?: UpdateKnowledgeBaseParamChunkConfigurationPreprocessRules;
  overlapSize?: number;
  headingLevel?: number;
}

export interface UpdateKnowledgeBaseParamChunkConfigurationPreprocessRules {
  replaceConsecutiveWhitespace?: boolean;
  removeUrlsAndEmails?: boolean;
}

export interface UpdateKnowledgeBaseParamSearchConfiguration {
  mode?: string;
  topK?: number;
  rankAlgorithm?: string;
  rrfK?: number;
  vectorWeight?: number;
  rerankEnabled?: boolean;
  rerankModel?: string;
}

export interface CreateKnowledgeBaseSourceParam {
  description?: string;
  filterPattern?: string;
  source?: KnowledgeBaseSourceParameters;
  roleName?: string;
  runOptions?: KnowledgeBaseSourceRunOptions;
  eventStreamingName?: string;
}

export interface KnowledgeBaseSourceParameters {
  sourceOSSParameters?: KnowledgeBaseSourceParametersSourceOSSParameters;
  sourceFeiShuDocsParameters?: KnowledgeBaseSourceParametersSourceFeiShuDocsParameters;
}

export interface KnowledgeBaseSourceParametersSourceOSSParameters {
  roleName?: string;
  bucketName?: string;
  prefix?: string;
  loadMode?: string;
  loadFormat?: string;
  delimiter?: string;
  fileExtensions?: Array<string>;
}

export interface KnowledgeBaseSourceParametersSourceFeiShuDocsParameters {
  appId?: string;
  appSecret?: string;
  knowledgeSpaceName?: string;
  loadMode?: string;
}

export interface KnowledgeBaseSourceRunOptions {
  maximumTasks?: number;
  errorsTolerance?: string;
  retryStrategy?: KnowledgeBaseSourceRunOptionsRetryStrategy;
  deadLetterQueue?: KnowledgeBaseSourceRunOptionsDeadLetterQueue;
  batchWindow?: KnowledgeBaseSourceRunOptionsBatchWindow;
  businessOption?: KnowledgeBaseSourceRunOptionsBusinessOption;
  throttling?: number;
}

export interface KnowledgeBaseSourceRunOptionsRetryStrategy {
  pushRetryStrategy?: string;
  maximumEventAgeInSeconds?: number;
  maximumRetryAttempts?: number;
}

export interface KnowledgeBaseSourceRunOptionsDeadLetterQueue {
  arn?: string;
  network?: string;
  vpcId?: string;
  vSwitchIds?: string;
  securityGroupId?: string;
}

export interface KnowledgeBaseSourceRunOptionsBatchWindow {
  countBasedWindow?: number;
  timeBasedWindow?: number;
}

export interface KnowledgeBaseSourceRunOptionsBusinessOption {
  businessMode?: string;
  minCapacityUnitCount?: number;
  maxCapacityUnitCount?: number;
}

export interface KnowledgeBaseSourceConfig {
  description?: string;
  filterPattern?: string;
  source?: KnowledgeBaseSourceParameters;
  roleName?: string;
  runOptions?: KnowledgeBaseSourceRunOptions;
}

export interface ListKnowledgeBaseSourcesParam {
  maxResults?: number;
  nextToken?: string;
  namePrefix?: string;
}

export interface UpdateKnowledgeBaseSourceParam {
  description?: string;
  filterPattern?: string;
  source?: KnowledgeBaseSourceParameters;
  roleName?: string;
  runOptions?: KnowledgeBaseSourceRunOptions;
}

export interface AssetDownloadUrlResult {
  assetId?: string;
  downloadUrl?: string;
  expiresAt?: string;
  fileName?: string;
  contentType?: string;
}

export interface AssetResult {
  assetId?: string;
  knowledgeBaseId?: string;
  workspaceId?: string;
  name?: string;
  fileName?: string;
  contentType?: string;
  sizeBytes?: number;
  chunkCount?: number;
  sourceType?: string;
  sourceUri?: string;
  sourceModifiedTime?: number;
  chunkConfiguration?: AssetResultChunkConfiguration;
  status?: string;
  enabled?: boolean;
  publishedResultAvailable?: boolean;
  lastError?: AssetResultLastError;
  createdAt?: string;
  updatedAt?: string;
  metadata?: Array<AssetResultMetadataItem>;
}

export interface AssetResultChunkConfiguration {
  strategy?: string;
  separator?: string;
  maxChunkSize?: number;
  overlapSize?: number;
  headingLevel?: number;
  preprocessRules?: AssetResultChunkConfigurationPreprocessRules;
}

export interface AssetResultChunkConfigurationPreprocessRules {
  replaceConsecutiveWhitespace?: boolean;
  removeUrlsAndEmails?: boolean;
}

export interface AssetResultLastError {
  code?: string;
  message?: string;
}

export interface AssetResultMetadataItem {
  key?: string;
  value?: string;
}

export interface BeginAssetUploadResult {
  assetId?: string;
  uploadId?: string;
  status?: string;
  contentType?: string;
  uploadUrl?: string;
  expiresAt?: string;
  headers?: Record<string, string>;
}

export interface ChunkResult {
  assetId?: string;
  chunkSeq?: number;
  chunkToken?: string;
  fileName?: string;
  content?: string;
  titlePath?: string;
  sourceLocation?: string;
  chunkSize?: number;
  createdAt?: string;
  updatedAt?: string;
  enabled?: boolean;
}

export interface KnowledgeBaseResult {
  knowledgeBaseId?: string;
  tenantId?: string;
  workspaceId?: string;
  name?: string;
  description?: string;
  status?: string;
  embeddingModel?: string;
  embeddingDimension?: number;
  chunkConfiguration?: KnowledgeBaseResultChunkConfiguration;
  searchConfiguration?: KnowledgeBaseResultSearchConfiguration;
  lastError?: KnowledgeBaseResultLastError;
  createdAt?: string;
  updatedAt?: string;
  regionId?: string;
  metadataSchema?: Array<KnowledgeBaseResultMetadataSchemaItem>;
}

export interface KnowledgeBaseResultChunkConfiguration {
  strategy?: string;
  separator?: string;
  maxChunkSize?: number;
  overlapSize?: number;
  headingLevel?: number;
  preprocessRules?: KnowledgeBaseResultChunkConfigurationPreprocessRules;
}

export interface KnowledgeBaseResultChunkConfigurationPreprocessRules {
  replaceConsecutiveWhitespace?: boolean;
  removeUrlsAndEmails?: boolean;
}

export interface KnowledgeBaseResultSearchConfiguration {
  mode?: string;
  topK?: number;
  rankAlgorithm?: string;
  rrfK?: number;
  vectorWeight?: number;
  rerankEnabled?: boolean;
  rerankModel?: string;
}

export interface KnowledgeBaseResultLastError {
  code?: string;
  message?: string;
}

export interface KnowledgeBaseResultMetadataSchemaItem {
  name?: string;
  type?: string;
  valueMode?: string;
  value?: string;
}

export interface SearchKnowledgeBaseResult {
  timeSpent?: number;
  scoreType?: string;
  chunks?: Array<SearchKnowledgeBaseResultChunksItem>;
}

export interface SearchKnowledgeBaseResultChunksItem {
  assetId?: string;
  assetName?: string;
  chunkSeq?: number;
  chunkToken?: string;
  fileName?: string;
  content?: string;
  titlePath?: string;
  sourceLocation?: string;
  score?: number;
  scores?: SearchKnowledgeBaseResultChunksItemScores;
}

export interface SearchKnowledgeBaseResultChunksItemScores {
  vector?: number;
  keyword?: number;
  fusion?: number;
  rerank?: number;
}

export interface UpdateChunksResult {
  assetId?: string;
  knowledgeBaseId?: string;
  workspaceId?: string;
  status?: string;
  publishedResultAvailable?: boolean;
  chunkUpdate?: UpdateChunksResultChunkUpdate;
  lastError?: UpdateChunksResultLastError;
  updatedAt?: string;
}

export interface UpdateChunksResultChunkUpdate {
  clientToken?: string;
  results?: Array<UpdateChunksResultChunkUpdateResultsItem>;
  totalCount?: number;
  failedCount?: number;
  expiresAt?: string;
}

export interface UpdateChunksResultChunkUpdateResultsItem {
  chunkSeq?: number;
  status?: string;
  success?: boolean;
  failureReason?: string;
}

export interface UpdateChunksResultLastError {
  code?: string;
  message?: string;
}

export interface CreateKnowledgeBaseSourceResult {
  eventStreamingARN?: string;
}

export interface KnowledgeBaseSourceResult {
  eventStreamingName?: string;
  description?: string;
  source?: KnowledgeBaseSourceResultSource;
  filterPattern?: string;
  sink?: KnowledgeBaseSourceResultSink;
  runOptions?: KnowledgeBaseSourceResultRunOptions;
  status?: string;
  resourceGroupId?: string;
  detailedStatus?: KnowledgeBaseSourceResultDetailedStatus;
}

export interface KnowledgeBaseSourceResultSource {
  sourceOSSParameters?: KnowledgeBaseSourceResultSourceSourceOSSParameters;
  sourceFeiShuDocsParameters?: KnowledgeBaseSourceResultSourceSourceFeiShuDocsParameters;
}

export interface KnowledgeBaseSourceResultSourceSourceOSSParameters {
  roleName?: string;
  bucketName?: string;
  prefix?: string;
  loadMode?: string;
  loadFormat?: string;
  delimiter?: string;
  fileExtensions?: Array<string>;
}

export interface KnowledgeBaseSourceResultSourceSourceFeiShuDocsParameters {
  appId?: string;
  appSecret?: string;
  knowledgeSpaceName?: string;
  loadMode?: string;
}

export interface KnowledgeBaseSourceResultSink {
  sinkAgentCoreKnowledgeBaseParameters?: KnowledgeBaseSourceResultSinkSinkAgentCoreKnowledgeBaseParameters;
}

export interface KnowledgeBaseSourceResultSinkSinkAgentCoreKnowledgeBaseParameters {
  workspaceId?: string;
  knowledgeBaseId?: string;
  roleName?: string;
}

export interface KnowledgeBaseSourceResultRunOptions {
  maximumTasks?: number;
  retryStrategy?: KnowledgeBaseSourceResultRunOptionsRetryStrategy;
  errorsTolerance?: string;
  deadLetterQueue?: KnowledgeBaseSourceResultRunOptionsDeadLetterQueue;
  batchWindow?: KnowledgeBaseSourceResultRunOptionsBatchWindow;
  businessOption?: KnowledgeBaseSourceResultRunOptionsBusinessOption;
  throttling?: number;
}

export interface KnowledgeBaseSourceResultRunOptionsRetryStrategy {
  pushRetryStrategy?: string;
  maximumEventAgeInSeconds?: number;
  maximumRetryAttempts?: number;
}

export interface KnowledgeBaseSourceResultRunOptionsDeadLetterQueue {
  arn?: string;
  network?: string;
  vpcId?: string;
  vSwitchIds?: string;
  securityGroupId?: string;
}

export interface KnowledgeBaseSourceResultRunOptionsBatchWindow {
  countBasedWindow?: number;
  timeBasedWindow?: number;
}

export interface KnowledgeBaseSourceResultRunOptionsBusinessOption {
  businessMode?: string;
  minCapacityUnitCount?: number;
  maxCapacityUnitCount?: number;
}

export interface KnowledgeBaseSourceResultDetailedStatus {
  tPS?: number;
  delayTime?: number;
  diffOffset?: number;
  extensions?: Record<string, unknown>;
}
