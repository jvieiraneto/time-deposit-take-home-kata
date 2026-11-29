package org.ikigaidigital.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;

// The columns mirror the V1 migration, which owns the schema; ddl-auto=validate checks the names and types.
@Entity
@Table(name = "time_deposits")
public class TimeDepositEntity {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "plan_type", nullable = false)
    private String planType;

    @Column(name = "days", nullable = false)
    private int days;

    @Column(name = "balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;

    @OneToMany
    @JoinColumn(name = "time_deposit_id", nullable = false)
    private List<WithdrawalEntity> withdrawals;

    protected TimeDepositEntity() {}

    public Integer getId() {
        return id;
    }

    public String getPlanType() {
        return planType;
    }

    public int getDays() {
        return days;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public List<WithdrawalEntity> getWithdrawals() {
        return withdrawals;
    }
}
