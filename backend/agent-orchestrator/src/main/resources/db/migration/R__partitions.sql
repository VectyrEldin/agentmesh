-- Flyway repeatable migration：两张分区表按月预建（当月 + premake 3，对齐 §5.2 p_premake := 3）
-- 唯一生效的分区管理路径；另一路径不启用，避免同时生效导致分区冲突（§5.2 二选一硬约束）
-- Dev-Local 非部署、非生产：不承诺备份 / 分区滚动 SLO（§1.3.1 / §11.4）；
-- 部署档分区滚动由运维任务承接，路径与本文件同源、不叠加第二套管理器。

DO $$
DECLARE
base_month date := date_trunc('month', now())::date;
    i          int;
    part_start date;
    part_end   date;
    part_name  text;
    parent     text;
BEGIN
    FOREACH parent IN ARRAY ARRAY['audit_logs', 'token_costs'] LOOP
        FOR i IN 0..3 LOOP
            part_start := (base_month + (i || ' month')::interval)::date;
            part_end   := (base_month + ((i + 1) || ' month')::interval)::date;
            part_name  := parent || '_' || to_char(part_start, 'YYYY_MM');

            IF to_regclass('public.' || part_name) IS NULL THEN
                EXECUTE format(
                    'CREATE TABLE %I PARTITION OF %I '
                 || 'FOR VALUES FROM (%L) TO (%L)',
                    part_name, parent, part_start::text, part_end::text);
END IF;
END LOOP;
END LOOP;
END
$$;