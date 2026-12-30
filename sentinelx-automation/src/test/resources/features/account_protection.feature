@regression
Feature: Account protection
  Money cannot leave a frozen account, and only authorised staff release held payments.

  Background:
    Given an active account exists

  @smoke @critical @negative
  Scenario: A frozen account refuses payments
    Given the account is frozen
    When a payment of "10.00" is made from country "US"
    Then the request should be refused with status 422 and code "ACCOUNT_FROZEN"

  @critical @negative
  Scenario Outline: <role> cannot approve a flagged transaction
    When a payment of "15000.00" is made from country "US"
    And the <role> tries to approve the transaction
    Then the request should be refused with status 403 and code "ACCESS_DENIED"

    Examples:
      | role         |
      | AUDITOR      |
      | INVESTIGATOR |
