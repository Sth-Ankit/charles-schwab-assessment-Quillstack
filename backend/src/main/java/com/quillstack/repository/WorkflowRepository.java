package com.quillstack.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class WorkflowRepository {
    private final JdbcTemplate db;

    public WorkflowRepository(JdbcTemplate db) { this.db = db; }

    public List<Map<String, Object>> findRun(String id) {
        return db.queryForList("select * from workflow_runs where id=?", id);
    }

    public List<Map<String, Object>> tasks(String id) {
        return db.queryForList("select id,node_key,status from workflow_tasks where run_id=? order by node_key", id);
    }

    public List<Map<String, Object>> edges(String id) {
        return db.queryForList("select p.node_key source,s.node_key target from task_dependencies d "
                + "join workflow_tasks p on p.id=d.predecessor_id "
                + "join workflow_tasks s on s.id=d.successor_id where s.run_id=?", id);
    }

    public List<Map<String, Object>> activeArtifacts(String id) {
        return db.queryForList("select kind,content from artifacts where run_id=? and status='active'", id);
    }
}
