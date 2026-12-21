create table outbox_messages (
 id varchar(36) not null primary key, routing_key varchar(100) not null,
 payload longtext not null, state varchar(16) not null, attempts integer not null,
 next_attempt timestamp(6) not null, index ix_outbox_pending(state,next_attempt)
);
