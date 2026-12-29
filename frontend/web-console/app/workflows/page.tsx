import type { ServerDataClientContract } from '../../state/slices';

/** 列表 / 详情 / 模板只在此层取数（§4.5）；ServerDataClientContract 由运行时注入。 */
export interface WorkflowListPageProps {
    readonly tenantId: string;
    readonly data: ServerDataClientContract;
}

export async function WorkflowListPage(props: WorkflowListPageProps) {
    const query = props.data.workflowList(props.tenantId);
    return query.fetch(new AbortController().signal);
}

/** Next.js 16 App Router 默认导出：服务端页面边界，不把服务端数据写进 UI slice。 */
export default function WorkflowsPage() {
    return (
        <main>
            <h1>工作流</h1>
        </main>
    );
}