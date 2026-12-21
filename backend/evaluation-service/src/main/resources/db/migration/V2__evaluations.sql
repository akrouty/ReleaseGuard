create table evaluations (
 id bigint not null auto_increment primary key, submission_id bigint not null unique,
 release_id bigint not null, application_id bigint not null, environment_id bigint not null,
 policy_version_id bigint not null, commit_sha varchar(40) not null,
 requested_at timestamp(6) not null, evaluated_at timestamp(6) not null,
 verdict varchar(32) not null, evidence_snapshot longtext not null, policy_snapshot longtext not null
);
create table rule_results (
 id bigint not null auto_increment primary key, evaluation_id bigint not null,
 metric varchar(64) not null, operator varchar(16) not null,
 expected_value decimal(24,8), observed_value decimal(24,8), status varchar(16) not null,
 reason varchar(512) not null, recommendation varchar(512),
 unique(evaluation_id,metric), foreign key(evaluation_id) references evaluations(id)
);
