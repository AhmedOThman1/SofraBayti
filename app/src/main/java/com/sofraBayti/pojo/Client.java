package com.sofraBayti.pojo;

public class Client extends User{

    public PaymentCardInfo paymentCardInfo;
    public Double totalBalance;

    public Client() {
        totalBalance =0.0;
    }
}
