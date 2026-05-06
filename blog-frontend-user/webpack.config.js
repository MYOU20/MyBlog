
const path = require('path');
const { VueLoaderPlugin } = require('vue-loader');
const HtmlWebpackPlugin = require('html-webpack-plugin');

module.exports = {
    mode: 'development',
    entry: './src/main.js',
    output: {
        path: path.resolve(__dirname, 'dist'),
        filename: 'bundle.js',
        publicPath: '/'
    },
    module: {
        rules: [
            {
                test: /\.vue$/,
                loader: 'vue-loader'
            },
            {
                test: /\.js$/,
                loader: 'babel-loader',
                exclude: /node_modules/
            },
            {
                test: /\.css$/,
                use: ['style-loader', 'css-loader']
            }
        ]
    },
    plugins: [
        new VueLoaderPlugin(),
        new HtmlWebpackPlugin({
            template: './index.html',
            filename: 'index.html',
            inject: true, // 自动注入脚本
            publicPath: '/' // 确保使用绝对路径
        })
    ],
    resolve: {
        alias: {
            vue: 'vue/dist/vue.esm-bundler.js'
        },
        extensions: ['.js', '.vue', '.json']
    },
    devServer: {
        port: 8082,
        host: '0.0.0.0', // 允许外部访问
        historyApiFallback: {
            index: '/index.html',
            disableDotRule: true
        },
        static: {
            directory: path.join(__dirname, 'dist'),
            publicPath: '/'
        },
        proxy: {
            '/api': {
                target: 'http://localhost:8081',
                changeOrigin: true,
                secure: false
            },
            '/uploads': {
                target: 'http://localhost:8081',
                changeOrigin: true,
                secure: false
            }
        }
    }
};

