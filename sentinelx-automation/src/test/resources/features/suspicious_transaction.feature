@regression
Feature: Suspicious transaction detection
  Risky payments are scored, explained and routed for review.

  Background:
    Given an active account exists
    And the fraud detection rules are configured

  @smoke @critical
  Scenario: High-risk transaction should be flagged
    When a transaction exceeding the configured risk threshold is created
    Then the transaction should be flagged
    And a fraud alert should be generated
    And the risk score should be visible

  @critical
  Scenario Outline: Risk decision for a payment of <amount> from <country>
    When a payment of "<amount>" is made from country "<country>"
    Then the transaction status should be "<status>"
    And the risk score should be <score>

    Examples:
      | amount   | country | status   | score |
      | 25.00    | US      | APPROVED | 0     |
      | 25.00    | BR      | APPROVED | 30    |
      | 10000.00 | US      | FLAGGED  | 60    |
      | 10000.00 | BR      | BLOCKED  | 90    |
      | 60000.00 | US      | BLOCKED  | 90    |

  @negative
  Scenario Outline: Invalid <field> is rejected
    When a transaction is submitted with <field> set to "<value>"
    Then the request should be refused with status 400 and code "VALIDATION_FAILED"

    Examples:
      | field         | value |
      | currency      | XXX   |
      | amount        | -5    |
      | country       | USA   |
      | accountNumber |       |
