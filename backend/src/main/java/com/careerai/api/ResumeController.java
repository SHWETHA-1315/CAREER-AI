package com.careerai.api;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class ResumeController {
    private static final List<String> SKILLS = List.of("java","python","javascript","typescript","react","spring boot","sql","postgresql","mysql","git","docker","aws","html","css","machine learning","scikit-learn","rest api","communication","leadership","excel","c++","kotlin","data analysis","linux","testing","junit");
    private static final Map<String,List<String>> ROLE_SKILLS = Map.of(
        "Java Backend Developer", List.of("java","spring boot","sql","rest api","git","testing"),
        "Full Stack Developer", List.of("java","react","javascript","sql","rest api","git"),
        "Software Engineer Intern", List.of("java","python","git","sql","testing")
    );
    @GetMapping("/health") public Map<String,String> health(){ return Map.of("status","ok","service","CareerAI API"); }

    @PostMapping(value="/resumes/analyze", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> analyze(@RequestPart("file") MultipartFile file) throws Exception {
        if(file.isEmpty() || !(Objects.equals(file.getContentType(), "application/pdf") || file.getOriginalFilename() != null && file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".pdf"))) throw new IllegalArgumentException("Upload a PDF resume.");
        String text;
        try(var pdf=Loader.loadPDF(file.getBytes())) { text=new PDFTextStripper().getText(pdf); }
        String normalized=text.toLowerCase(Locale.ROOT);
        if(text.isBlank()) throw new IllegalArgumentException("This PDF has no selectable text. Please use a text-based PDF.");
        Set<String> skills=new LinkedHashSet<>(); for(String skill:SKILLS) if(Pattern.compile("(?i)(?<![a-z0-9])"+Pattern.quote(skill)+"(?![a-z0-9])").matcher(text).find()) skills.add(skill);
        List<Map<String,String>> issues=new ArrayList<>();
        if(!normalized.contains("linkedin.com")) issues.add(issue("Contact details","Add a LinkedIn profile URL","medium"));
        if(!normalized.contains("project")) issues.add(issue("Projects","Add 1–3 relevant projects with clear outcomes","high"));
        if(!normalized.contains("education")) issues.add(issue("Education","Add a clearly labeled Education section","high"));
        if(!normalized.contains("experience")) issues.add(issue("Experience","Add experience or project bullets with measurable outcomes","medium"));
        if(!normalized.contains("skills")) issues.add(issue("Skills","Add a clearly labeled Skills section","medium"));
        int score=Math.max(25, Math.min(98, 45 + (normalized.contains("education")?10:0) + (normalized.contains("skills")?10:0) + (normalized.contains("project")?12:0) + (normalized.contains("experience")?8:0) + (normalized.contains("linkedin.com")?5:0) + Math.min(10,skills.size())));
        List<Map<String,Object>> roles=new ArrayList<>();
        ROLE_SKILLS.forEach((name, required)->{ long count=required.stream().filter(skills::contains).count(); int match=(int)Math.round(count*100.0/required.size()); roles.add(Map.of("name",name,"match",match,"tag",match>=80?"Strong match":match>=60?"Good match":"Explore","desc","Recommended based on your current skills and experience.")); });
        roles.sort((a,b)->Integer.compare((int)b.get("match"),(int)a.get("match")));
        List<String> missing=ROLE_SKILLS.getOrDefault(roles.get(0).get("name").toString(),List.of()).stream().filter(s->!skills.contains(s)).toList();
        return Map.of("score",score,"skills",skills,"missing",missing,"roles",roles,"issues",issues,"draft",makeDraft(text,skills));
    }
    private Map<String,String> issue(String category,String detail,String severity){return Map.of("category",category,"detail",detail,"severity",severity);}
    private String makeDraft(String source,Set<String> skills){
        String clean=source.replaceAll("(?m)\\s+"," ").trim(); if(clean.length()>1800) clean=clean.substring(0,1800);
        String skillText=skills.isEmpty()?"Add the skills detected in your resume here.":String.join(", ",skills);
        return "YOUR NAME\nCity, State | email@example.com | +91 XXXXX XXXXX | linkedin.com/in/your-profile\n\nPROFESSIONAL SUMMARY\nWrite 2–3 concise lines tailored to the role you want. Use evidence from your projects and experience.\n\nTECHNICAL SKILLS\n"+skillText+"\n\nPROJECTS\nProject Name | Tools used\n• Describe what you built, the action you took, and a truthful measurable result.\n\nEDUCATION\nDegree | College | Graduation year\n\nEXPERIENCE\nRole | Organization | Dates\n• Add an achievement with an action verb and a measurable outcome.\n\nSOURCE NOTES (review and replace with accurate details)\n"+clean;
    }
}
