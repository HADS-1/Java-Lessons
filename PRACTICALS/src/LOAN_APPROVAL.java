/* LOAN Underwriting Decision Engine
Create a comprehensive loan approval system that:
i. Takes 15+ parameters (credit score, income, debt-to-income ratio,
 employment history, and more)
ii. Uses weighted scoring across 5 different risk models
iii. Implements complex conditional logic with tiered approvals
iv. Calculates interest rates based on risk bands
v. Generates loan terms with amortization preview, that must handle edge
cases like co-signers and collateral
 */

class Applicant{
    int credit_score;
    double income;
    double debt_to_income;
    int employment_years;
    boolean has_collateral;
    boolean has_cosigner;

    Applicant(int score, double income, double debt, int years, boolean collateral,
              boolean cosigner){
        this.credit_score = score;
        this.income = income;
        this.debt_to_income = debt;
        this.employment_years = years;
        this.has_collateral = collateral;
        this.has_cosigner = cosigner;
    }
}

class Loan_decision{
    static double calculate_risk_score(Applicant a){
        double score = 0;

        // Risk Model 1: Credit Score(30%)
        score += (a.credit_score / 850.00) * 30;

        // Risk Model 2: Income Stability (20%)
        score += (a.income >= 3000 ? 20 : 10);

        // Risk Model 3: Debt to income ratio (20%)
        score +=(a.debt_to_income < 0.4 ? 20 : 10);

        // Risk Model 4: Employment History (15%)
        score += (a.employment_years >= 3 ? 15 : 8);

        // Risk Model 5: Security (15%)
        if(a.has_collateral || a.has_cosigner)
            score += 15;
        return score;
    }

    static String approval_tier(double risk_score){
        if (risk_score > 80)
            return "Approved";
        else if (risk_score >= 60)
            return "Conditional Approved";
        else
            return "Rejected";
    }

    static double interest_rate (double risk_score){
        if (risk_score > 80)
            return 8.0;
        else if (risk_score >= 60)
            return 12.0;
        else
            return 0.0;
    }

    static void amortization_preview(double loan_amount, double rate, int year){
        double monthly_rate = rate / 100 / 12;
        int months = year * 12 ;

        double monthly_payment = (loan_amount * monthly_rate) / (1- Math.pow(1 + monthly_rate, - months));
        System.out.println("Monthly Payment: " + Math.round(monthly_payment* 100) / 100.0);
    }
}

public class LOAN_APPROVAL {
    public static void main(String[] args){
        Applicant applicant = new Applicant(
                700,
                5000,
                0.35,
                4,
                true,
                false
        );
        double risk_score = Loan_decision.calculate_risk_score(applicant);
        String decision = Loan_decision.approval_tier(risk_score);
        double rate = Loan_decision.interest_rate(risk_score);

        System.out.println("Risk Score: " + risk_score);
        System.out.println("Decision: " + decision);

        if (!decision.equals("Rejected")){
            System.out.println("Interest Rate: " + rate + "%");
            Loan_decision.amortization_preview(10000.0, rate, 3);
        }
    }
}
