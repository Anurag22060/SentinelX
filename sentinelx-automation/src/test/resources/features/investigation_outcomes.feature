@regression @critical
Feature: Investigation outcomes
  The investigator's decision settles the held payment and protects the account.

  Background:
    Given an active account exists
    When a payment of "15000.00" is made from country "US"

  Scenario Outline: Decision <decision>
    When the investigator decides the alert is "<decision>"
    Then the reviewed transaction becomes "<transaction>" and the account is "<account>"
    And the investigation history records the decision "<decision>"

    Examples:
      | decision        | transaction | account |
      | CONFIRMED_FRAUD | REJECTED    | FROZEN  |
      | FALSE_POSITIVE  | APPROVED    | ACTIVE  |
