/* 2. ATM Cash Dispensing Optimization
Design an ATM that dispenses cash using the most efficient combination of bills. Constraints:
i. Denominations: $100, $50, $20, $10, $5, $1. Must minimize total number of bills
ii. Must maintain physical bill limits (track remaining bills in ATM)
iii. Handle multiple account balances and daily withdrawals limits
iv. Implement "dispense failure" scenarios when certain denominations are low.
*/

import java.util.*;

class Account {
    double balance;
    double dailyLimit;
    double withdrawnToday;

    Account(double bal, double limit){
        this.balance = bal;
        this.dailyLimit = limit;
        this.withdrawnToday = 0;
    }
}

class ATM {
    // Denominations and available bills (ordered)
    Map<Integer, Integer> cash = new LinkedHashMap<>();

    ATM(){
        cash.put(100, 10);
        cash.put(50, 10);
        cash.put(20, 20);
        cash.put(10, 30);
        cash.put(5, 20);
        cash.put(1, 50);
    }

    void withdraw(Account account, int amount){

        // Step1: Account balance check
        if(amount > account.balance){
            System.out.println("Transaction failed: Insufficient account balance.");
            return;
        }
        // Step2: Daily Limit check
        if(account.withdrawnToday + amount > account.dailyLimit){
            System.out.println("Transaction failed: Daily withdrawal limit exceeded. ");
            return;
        }
        // Step3: Calculate optimal bill combination
        Map<Integer, Integer> billsToDispense = new LinkedHashMap<>();
        int remainingAmount = amount;
        for (int denom : cash.keySet()){
          int availableBills = cash.get(denom);
          int neededBills = remainingAmount / denom;
          int billsUsed = Math.min(neededBills, availableBills);

          if(billsUsed > 0 ) {
              billsToDispense.put(denom, billsUsed);
              remainingAmount -= billsUsed * denom;
          }
        }
        // Step4: Dispense failure scenario
        if (remainingAmount != 0){
            System.out.println("Transaction failed: ATM cannot dispense the" +
                    " requested amount with available denominations.");
            return;
        }
        // Step5: Dispense cash and update ATM and Account
        for (int denom : billsToDispense.keySet()){
            cash.put(denom, cash.get(denom) - billsToDispense.get(denom));
        }
        account.balance -= amount;
        account.withdrawnToday += amount;

        //Step6: Display Result
        System.out.println("Cash dispensed Successfully");
        for(int denom : billsToDispense.keySet()){
            System.out.println("$ " + denom + " X " + billsToDispense.get(denom));
        }
        System.out.println("Remaining balance: $" + account.balance);
    }
}

public class ATM_CASH {
    public static void main(String[] args){
        Account userAccount = new Account(2000, 500);
        ATM atm = new ATM();
        atm.withdraw(userAccount, 200);
        atm.withdraw(userAccount, 10);
    }
}
