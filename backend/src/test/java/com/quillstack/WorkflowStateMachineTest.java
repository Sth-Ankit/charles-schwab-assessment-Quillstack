package com.quillstack;
import com.quillstack.workflow.WorkflowStateMachine;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class WorkflowStateMachineTest { @Test void acceptsGovernedTransitions(){assertTrue(WorkflowStateMachine.allowed("PENDING","RUNNING"));assertTrue(WorkflowStateMachine.allowed("RUNNING","SAFE_STOPPED"));assertFalse(WorkflowStateMachine.allowed("COMPLETED","RUNNING"));} }
