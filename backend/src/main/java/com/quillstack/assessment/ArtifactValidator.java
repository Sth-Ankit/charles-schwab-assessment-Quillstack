package com.quillstack.assessment;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
@Component
public class ArtifactValidator {
    public Result validate(List<Map<String,Object>> files) {
        List<String> findings=new ArrayList<>(); int checked=0;
        for(Map<String,Object> file:files){checked++; String path=String.valueOf(file.getOrDefault("path","")); String content=String.valueOf(file.getOrDefault("content",""));
            if(path.isBlank()||path.startsWith("/")||path.contains("..")||path.length()>240) findings.add(path+": unsafe path");
            if(content.isBlank()) findings.add(path+": empty content");
            if(content.length()>1_000_000) findings.add(path+": content exceeds limit");
            if(content.contains("assert True")||content.contains("TODO")||content.contains("FIXME")||content.contains("Generated candidate")) findings.add(path+": placeholder or unresolved marker");
        }
        int score=checked==0?0:Math.max(0,100-(findings.size()*20)); return new Result(findings.isEmpty()&&checked>0,score,findings,checked);
    }
    public record Result(boolean passed,int score,List<String> findings,int filesChecked) {}
}
