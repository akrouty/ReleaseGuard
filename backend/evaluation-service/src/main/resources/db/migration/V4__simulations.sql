create index ix_evaluations_history on evaluations(application_id,environment_id,requested_at,id);
create table simulation_runs (
 id bigint not null auto_increment primary key,
 application_id bigint not null, environment_id bigint not null,
 baseline_policy_version_id bigint not null, candidate_policy_version_id bigint not null,
 period_from datetime(6) not null, period_to datetime(6) not null,
 created_at timestamp(6) not null, requested_by varchar(255) not null,
 sample_limit integer not null, matching_count bigint not null, sample_size integer not null,
 truncated boolean not null, pass_to_non_pass integer not null, non_pass_to_pass integer not null,
 changed_verdicts integer not null, distinct_releases integer not null, impacted_releases integer not null,
 baseline_snapshot longtext not null, candidate_snapshot longtext not null, statistics longtext not null
);
create table simulation_items (
 id bigint not null auto_increment primary key, run_id bigint not null,
 historical_evaluation_id bigint not null, submission_id bigint not null, release_id bigint not null,
 requested_at timestamp(6) not null, historical_verdict varchar(32) not null,
 baseline_verdict varchar(32) not null, candidate_verdict varchar(32) not null,
 transition varchar(32) not null, baseline_results longtext not null, candidate_results longtext not null,
 unique(run_id,historical_evaluation_id), index ix_simulation_items_run(run_id,id),
 foreign key(run_id) references simulation_runs(id)
);
