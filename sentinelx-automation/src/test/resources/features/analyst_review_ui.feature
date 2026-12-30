@ui @regression
Feature: Analyst review in the web application

  Background:
    Given an active account exists
    When a payment of "15000.00" is made from country "US"

  @smoke @critical
  Scenario: Analyst reads the explanation and rejects the payment
    When the analyst opens the flagged transaction in the web application
    Then the screen explains that rule "HIGH_AMOUNT" fired
    When the analyst rejects it
    Then the screen shows the status "REJECTED"
