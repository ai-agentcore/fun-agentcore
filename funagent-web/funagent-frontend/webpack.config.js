const path = require("path");
const webpack = require("webpack");
const HtmlWebpackPlugin = require("html-webpack-plugin");

const DEV_SERVER_PORT = Number(process.env.PORT) || 3016;
const backendTarget = process.env.BACKEND_URL || "http://localhost:8082";

module.exports = {
  mode: "development",
  entry: "./src/index.tsx",
  output: {
    path: path.resolve(__dirname, "dist"),
    filename: "bundle.js",
    // 一体化部署时页面在 /user/ 下，资源需从 /user/ 加载
    publicPath: "/user/",
  },
  module: {
    rules: [
      {
        test: /\.(ts|tsx)$/,
        exclude: /node_modules/,
        use: {
          loader: "babel-loader",
          options: {
            presets: [
              [
                "@babel/preset-react",
                {
                  development: true,
                },
              ],
              "@babel/preset-env",
              "@babel/preset-typescript",
            ],
          },
        },
      },
      {
        test: /\.css$/,
        use: [
          "style-loader",
          { loader: "css-loader", options: { url: false } },
          "postcss-loader",
        ],
      },
      {
        test: /\.less$/,
        use: [
          "style-loader", // 将 CSS 注入 DOM
          // 或者使用 'mini-css-extract-plugin/loader' 用于生产环境
          "css-loader", // 解析 @import 和 url()
          {
            loader: "less-loader", // 编译 Less 为 CSS
            options: {
              lessOptions: {
                javascriptEnabled: true, // 重要：很多阿里组件库依赖此选项
              },
            },
          },
        ],
      },

      {
        test: /\.svg$/i,
        type: "asset/resource",
        generator: {
          filename: "[name][ext]",
        },
      },
    ],
  },
  resolve: {
    extensions: [".ts", ".tsx", ".js", ".jsx"],
    alias: {
      react: path.resolve(__dirname, "node_modules/react"),
      "react-dom": path.resolve(__dirname, "node_modules/react-dom"),
    },
  },
  watchOptions: {
    ignored: /node_modules/,
    aggregateTimeout: 300,
    poll: 1000,
  },
  devServer: {
    port: DEV_SERVER_PORT,
    // 默认 compress: true 会对代理响应做 gzip，SSE（text/event-stream）常被整段缓冲，
    // 前端表现为知识库助手 / Chat 等流式回复一次性出现；本地开发需关闭。
    compress: false,
    // 本地开发允许任意 Host；若经隧道访问，可追加自定义域后缀（如 ".example.com"）
    allowedHosts: "all",
    historyApiFallback: {
      index: "/user/index.html",
      rewrites: [
        { from: /^\/$/, to: "/user/index.html" },
        { from: /^\/_p\/\d+\//, to: "/user/index.html" },
      ],
    },
    // 页面在 :3016、API 经同源 /api 转发到 AgentCore FunAgent 后端。
    proxy: {
      "/api": {
        target: backendTarget,
        changeOrigin: true,
      },
      // CLI 分发端点（install.sh / bin / version）由后端在干净根路径提供
      "/cli": {
        target: backendTarget,
        changeOrigin: true,
      },
    },
  },
  ignoreWarnings: [
    {
      module: /console-components-console-menu/,
      message: /export 'withRouter'/,
    },
  ],
  plugins: [
    new webpack.DefinePlugin({
      __MOCK_API__: JSON.stringify(process.env.MOCK_API === "true"),
      // 开发与一体化部署都使用同源 /api；开发环境由 devServer 代理到 8082。
      __API_BASE_URL__: JSON.stringify(
        process.env.API_BASE_URL !== undefined
          ? process.env.API_BASE_URL
          : "/api",
      ),
    }),
    new HtmlWebpackPlugin({
      template: "./index.html",
      inject: "body",
    }),
  ],
};
