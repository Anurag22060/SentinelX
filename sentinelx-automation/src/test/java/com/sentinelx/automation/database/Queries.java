package com.sentinelx.automation.database;

import java.util.List;
import java.util.Map;

public final class Queries {
    private Queries() {
    }

    public static Map<String, Object> transaction(String reference) {
        return Db.one("select t.*, a.account_number from transactions t join accounts a on a.id = t.account_id "
                + "where t.reference = ?", reference);
    }

    public static Map<String, Object> account(String number) {
        return Db.one("select * from accounts where account_number = ?", number);
    }

    public static long transactionCount(String accountNumber) {
        return Db.count("select count(*) from transactions t join accounts a on a.id = t.account_id "
                + "where a.account_number = ?", accountNumber);
    }

    public static List<Map<String, Object>> ruleHits(String reference) {
        return Db.query("select h.* from transaction_rule_hits h join transactions t on t.id = h.transaction_id "
                + "where t.reference = ? order by h.rule_code", reference);
    }

    public static List<Map<String, Object>> alertsFor(String reference) {
        return Db.query("select f.* from fraud_alerts f join transactions t on t.id = f.transaction_id "
                + "where t.reference = ?", reference);
    }

    public static List<Map<String, Object>> investigationHistory(String reference) {
        return Db.query("select e.* from investigation_events e join investigations i on i.id = e.investigation_id "
                + "where i.reference = ? order by e.id", reference);
    }

    public static List<String> auditActions(String entityId) {
        return Db.query("select action from audit_logs where entity_id = ? order by id", entityId).stream()
                .map(row -> (String) row.get("action")).toList();
    }
}
