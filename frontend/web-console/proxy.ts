import type { ProxyRequest, ProxyResult } from '../shared/contracts';
import { utcClock } from '../shared/contracts';

/** Next.js 16 正式请求边界：租户头透传 + UTC 时间标记（§4.5 / §2.4.1）；旧入口不采用。 */
export function proxy(request: ProxyRequest): ProxyResult {
    const tenantId = request.headers['x-tenant-id'] ?? '';
    if (!tenantId) {
        return { proceed: false, status: 400, reason: 'tenant claim missing' };
    }
    return {
        proceed: true,
        headers: {
            'x-tenant-id': tenantId,
            'x-request-utc': utcClock.now().iso
        }
    };
}