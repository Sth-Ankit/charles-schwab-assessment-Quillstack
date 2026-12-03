package com.quillstack;
import com.quillstack.assessment.ArtifactValidator;import org.junit.jupiter.api.Test;import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class ArtifactValidatorTest { @Test void acceptsUsefulArtifact(){var r=new ArtifactValidator().validate(List.of(Map.of("path","service.py","content","def run():\n    return True")));assertTrue(r.passed());} @Test void rejectsPlaceholderAndUnsafePath(){var r=new ArtifactValidator().validate(List.of(Map.of("path","../bad.py","content","assert True")));assertFalse(r.passed());assertFalse(r.findings().isEmpty());} }
