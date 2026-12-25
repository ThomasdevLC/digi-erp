package com.digicheese.digi_v2.services;

public interface IEmailService {

    // Null when emails can be sent
    String getUnavailableReason();

    void send(String recipient, String subject, String body);
}
