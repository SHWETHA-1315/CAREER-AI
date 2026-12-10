package com.careerai.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class ResumeController {
    private static final List<String> SKILLS = List.of("java","python","javascript","typescript","react","spring boot","sql","postgresql","mysql","git","docker","aws","html","css","machine learning","scikit-learn","rest api","communication","leadership","excel","c++","kotlin","data analysis","linux","testing","junit","c","c++","matlab","solidworks","autocad","fusion 360","catia","ansys","embedded systems","arduino","iot","robotics","mechanical design");
    private static final Map<String,List<String>> ROLE_SKILLS = Map.of(
        "Java Backend Developer", List.of("java","spring boot","sql","rest api","git","testing"),
        "Full Stack Developer", List.of("java","react","javascript","sql","rest api","git"),
        "Software Engineer Intern", List.of("java","python","git","sql","testing"),
        "Machine Learning Intern", List.of("python","machine learning","scikit-learn","sql","data analysis"),
        "Mechanical Design Engineer", List.of("solidworks","autocad","fusion 360","catia","mechanical design"),
        "Embedded Systems Engineer", List.of("c","c++","embedded systems","arduino","iot")
    );
    private final GoogleIdentityService identities;
    private final ResumeAnalysisRepository analyses;
    private final ObjectMapper json;

    public ResumeController(GoogleIdentityService identities, ResumeAnalysisRepository analyses, ObjectMapper json) {
        this.identities=identities; this.analyses=analyses; this.json=json;
    }

    @GetMapping("/health") public Map<String,String> health(){ return Map.of("status","ok","service","CareerAI API"); }

    @PostMapping(value="/resumes/analyze", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> analyze(@RequestHeader(value="Authorization", required=false) String auth,
            @RequestPart("file") MultipartFile file) throws Exception {
        String email = identities.verifyAuthorization(auth).path("email").asText();
        String filename = Optional.ofNullable(file.getOriginalFilename()).orElse("resume.pdf");
        if(file.isEmpty() || !(Objects.equals(file.getContentType(), "application/pdf") || filename.toLowerCase(Locale.ROOT).endsWith(".pdf")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload a PDF resume.");
        String text;
        try(var pdf=Loader.loadPDF(file.getBytes())) { text=new PDFTextStripper().getText(pdf); }
        String normalized=text.toLowerCase(Locale.ROOT);
        if(text.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This PDF has no selectable text. Please upload a text-based PDF.");
        Set<String> skills=new LinkedHashSet<>();
        for(String skill:SKILLS) if(Pattern.compile("(?i)(?<![a-z0-9])"+Pattern.quote(skill)+"(?![a-z0-9])").matcher(text).find()) skills.add(skill);
        List<Map<String,String>> issues=new ArrayList<>();
        if(!normalized.contains("linkedin.com")) issues.add(issue("Contact details","Add a LinkedIn profile URL","medium"));
        if(!normalized.contains("project")) issues.add(issue("Projects","Add relevant projects with clear outcomes","high"));
        if(!normalized.contains("education")) issues.add(issue("Education","Add a clearly labeled Education section","high"));
        if(!normalized.contains("experience")) issues.add(issue("Experience","Add experience or project bullets with measurable outcomes","medium"));
        if(!normalized.contains("skills")) issues.add(issue("Skills","Add a clearly labeled Skills section","medium"));
        int score=Math.max(20, Math.min(100, 45 + (normalized.contains("education")?10:0) + (normalized.contains("skills")?10:0) + (normalized.contains("project")?12:0) + (normalized.contains("experience")?8:0) + (normalized.contains("linkedin.com")?5:0) + Math.min(10,skills.size())));
        List<Map<String,Object>> roles=new ArrayList<>();
        ROLE_SKILLS.forEach((name, required)->{
            long count=required.stream().filter(skills::contains).count(); int match=(int)Math.round(count*100.0/required.size());
            roles.add(Map.of("name",name,"match",match,"tag",match>=80?"Strong match":match>=60?"Good match":"Explore",
                    "desc","Based on the skills detected in this resume.","skills",required));
        });
        roles.sort((a,b)->Integer.compare((int)b.get("match"),(int)a.get("match")));
        List<String> missing=ROLE_SKILLS.getOrDefault(roles.get(0).get("name").toString(),List.of()).stream().filter(s->!skills.contains(s)).toList();
        String draft=makeAtsDraft(text);
        ResumeAnalysisRecord record=new ResumeAnalysisRecord(email, filename, score, write(skills), write(missing), write(roles), write(issues), draft);
        analyses.save(record);
        return payload(record);
    }

    @PutMapping("/resumes/draft")
    public Map<String,Object> saveDraft(@RequestHeader(value="Authorization", required=false) String auth,
            @RequestBody Map<String,String> body) {
        String email=identities.verifyAuthorization(auth).path("email").asText();
        String draft=body.getOrDefault("draft","");
        if(draft.length()>20000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Resume draft is too long.");
        ResumeAnalysisRecord record=analyses.findFirstByOwnerEmailOrderByCreatedAtDesc(email)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Upload a resume before saving a draft."));
        record.updateDraft(draft); analyses.save(record);
        return Map.of("saved",true);
    }

    private String makeAtsDraft(String source) {
        String clean=source.replace('\u0000',' ').replaceAll("[\\t ]+"," ").replaceAll(" *\\n *","\\n").replaceAll("\\n{3,}","\\n\\n").trim();
        return clean.length()>20000?clean.substring(0,20000):clean;
    }
    private Map<String,String> issue(String category,String detail,String severity){return Map.of("category",category,"detail",detail,"severity",severity);}
    private String write(Object value){try{return json.writeValueAsString(value);}catch(Exception ex){throw new IllegalStateException("Could not save resume analysis.");}}
    private Object read(String value){try{return json.readValue(value,Object.class);}catch(Exception ex){return List.of();}}
    private Map<String,Object> payload(ResumeAnalysisRecord r){
        Map<String,Object> out=new LinkedHashMap<>();out.put("id",r.getId().toString());out.put("filename",r.getFilename());out.put("score",r.getScore());
        out.put("skills",read(r.getSkillsJson()));out.put("missing",read(r.getMissingJson()));out.put("roles",read(r.getRolesJson()));out.put("issues",read(r.getIssuesJson()));out.put("draft",r.getDraft());out.put("createdAt",r.getCreatedAt().toString());return out;
    }
}
