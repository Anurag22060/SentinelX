package com.sentinelx.automation.base;

import com.sentinelx.automation.clients.AccountClient;
import com.sentinelx.automation.clients.InvestigationClient;
import com.sentinelx.automation.clients.TransactionClient;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.models.TransactionRequest;
import io.restassured.response.Response;

/** Clients for each actor plus the arrange steps shared by API, database and end-to-end tests. */
public abstract class BaseApiTest {
    protected final AccountClient accounts = new AccountClient(Role.FRAUD_ANALYST);
    protected final TransactionClient transactions = new TransactionClient(Role.FRAUD_ANALYST);
    protected final InvestigationClient cases = new InvestigationClient(Role.INVESTIGATOR);

    /** A payment large enough to be FLAGGED (score 60) on a fresh account. */
    protected Response flaggedPayment(String account) {
        return transactions.create(TransactionRequest.payment(account, "15000.00"));
    }

    protected String newAccount() {
        return accounts.newAccount(200_000);
    }
}
