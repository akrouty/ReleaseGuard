package com.releaseguard.evaluation.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="outbox_messages")
public class OutboxMessage {
    @Id @Column(length=36) private String id;
    @Column(nullable=false,length=100) private String routingKey;
    @Column(nullable=false,columnDefinition="longtext") private String payload;
    @Column(nullable=false,length=16) private String state;
    @Column(nullable=false) private int attempts;
    @Column(nullable=false) private Instant nextAttempt;
    protected OutboxMessage() {}
    public OutboxMessage(String id,String key,String payload) {
        this.id=id; this.routingKey=key; this.payload=payload; state="PENDING"; nextAttempt=Instant.now();
    }
    public String getId() { return id; }
    public String getRoutingKey() { return routingKey; }
    public String getPayload() { return payload; }
    public String getState() { return state; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttempt() { return nextAttempt; }
    public void sent() { state="SENT"; }
    public void failed() {
        attempts++;
        if(attempts>=8) state="FAILED";
        else nextAttempt=Instant.now().plusSeconds(Math.min(300,1L<<attempts));
    }
    public void retry() { if("FAILED".equals(state)) { state="PENDING"; attempts=0; nextAttempt=Instant.now(); } }
}
