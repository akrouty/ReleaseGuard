create table approvals (
 id bigint not null auto_increment primary key,
 submission_id bigint not null unique,
 decision varchar(16) not null,
 reviewed_by varchar(255) not null,
 reviewed_at timestamp(6) not null,
 comment varchar(1000) not null,
 foreign key(submission_id) references submissions(id)
);
