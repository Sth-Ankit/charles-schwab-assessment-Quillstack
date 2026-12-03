package com.quillstack;
import com.quillstack.workflow.WorkflowDag;import org.junit.jupiter.api.Test;import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class WorkflowDagTest { @Test void findsReadyNodes(){Map<String,List<String>> g=Map.of("a",List.of(),"b",List.of("a"),"c",List.of("a"));assertEquals(Set.of("b","c"),WorkflowDag.ready(g,Set.of("a")));} @Test void rejectsCycles(){Map<String,List<String>> g=Map.of("a",List.of("b"),"b",List.of("a"));assertThrows(IllegalArgumentException.class,()->WorkflowDag.validateAcyclic(g));} }
