const path = require("path");
const webpack = require("webpack");
const HtmlWebpackPlugin = require("html-webpack-plugin");
const backendTarget = process.env.BACKEND_URL || "http://localhost:8082";

module.exports = {
  mode: "development",
  entry: "./src/index.tsx",
  output: {
    path: path.resolve(__dirname, "dist"),
    filename: "bundle.js",
    // 一体化部署时页面在 /admin/ 下，资源需从 /admin/ 加载
    publicPath: "/admin/",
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
        use: ["style-loader", "css-loader", "postcss-loader"],
      },
    ],
  },
  resolve: {
    extensions: [".ts", ".tsx", ".js", ".jsx"],
  },
  watchOptions: {
    ignored: /node_modules/,
    aggregateTimeout: 300,
    poll: 1000,
  },
  devServer: {
    port: 3020,
    allowedHosts: "all",
    historyApiFallback: {
      index: "/admin/index.html",
      rewrites: [
        { from: /^\/$/, to: "/admin/index.html" },
        { from: /^\/_p\/\d+\//, to: "/admin/index.html" },
      ],
    },
    // CLI 分发端点（install.sh / bin / version）由后端在干净根路径提供
    proxy: {
      "/api": {
        target: backendTarget,
        changeOrigin: true,
      },
      "/cli": {
        target: backendTarget,
        changeOrigin: true,
      },
    },
  },
  plugins: [
    new webpack.DefinePlugin({
      __MOCK_API__: JSON.stringify(process.env.MOCK_API === "true"),
      // 开发时通过 webpack 同源代理访问 8082；一体化部署同样使用 /api。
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
