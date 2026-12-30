# Test scenario matrix

## The nine end-to-end scenarios

| # | Scenario | Automated in |
|---|---|---|
| 1 | Account → transaction → rules → alert → investigation → confirmed fraud | `FraudLifecycleE2ETest.detectAlertInvestigateAndConfirmFraud`, `InvestigationUiTest`, `investigation_outcomes.feature` |
| 2 | Rapid transactions are detected | `rapidTransactionsAreDetectedAsSuspicious`, `FraudDetectionApiTest.rapidAndVelocityRulesFireOnABurst` |
| 3 | Frozen account refuses transactions | `frozenAccountRefusesNewTransactions`, `account_protection.feature` |
| 4 | Unauthorised approval is denied | `highRiskTransactionCannotBeApprovedWithoutPermission`, `account_protection.feature` |
| 5 | False positive keeps history and releases the payment | `falsePositiveReleasesTheTransactionAndKeepsHistory` |
| 6 | Duplicate submissions are idempotent | `simultaneousDuplicateSubmissionsCreateOneTransaction`, `TransactionApiTest.idempotencyKey...` |
| 7 | Concurrent spending stays consistent | `concurrentSpendingNeverOverdrawsTheAccount` |
| 8 | Invalid currency, negative amount, missing account | `invalid-transactions.json`, `businessRulesReject...`, `suspicious_transaction.feature` |
| 9 | Every sensitive operation is audited | `everySensitiveOperationLeavesAnAuditRecord` |

## Coverage by area

| Area | Positive | Negative / security | Database |
|---|---|---|---|
| Authentication | login per role, profile | bad credentials, missing, expired, forged and malformed tokens, deactivated user, headers | |
| Transactions | create, approve, reject, filter, sort, page, batch | validation, unknown account, currency, funds, wrong state | persistence, rollback, ledger |
| Fraud engine | each of the 8 rules, amount boundaries | removed device, rule permissions, bad thresholds | rule hits, alerts |
| Accounts | create, update, freeze, unfreeze, close, search | invalid payloads and limits, wrong state, roles, 404, 405 | status and audit |
| Investigations | open, assign, note, prioritise, decide, close | duplicate, illegal transition, missing comment, closed case, roles | ordered history |
| Users | create, update, deactivate | duplicate, weak password, self-deactivation, non-admin | |
| Analytics & audit | summary, trends, distribution, events | invalid ranges, role restriction | append-only |
| UI | login, dashboard, transaction, account, case, user flows | role-hidden controls, restricted URL, server errors | |
