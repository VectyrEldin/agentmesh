/** 最小根布局（Next.js 16 App Router 必需边界）；业务页面按 §4.5 分层补齐。 */
export const metadata = { title: 'AgentMesh', description: 'AgentMesh Web Console' };

export default function RootLayout({ children }: { children: React.ReactNode }) {
    return (
        <html lang="zh-CN">
            <body>{children}</body>
        </html>
    );
}
