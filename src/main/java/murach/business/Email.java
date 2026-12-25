package murach.business;

public class Email {
    private String to;
    private String from;    
    private String subject;
    private String body;
    private boolean bodyIsHTML;

    public Email() {
        this.to = "";
        this.from = "";
        this.subject = "";
        this.body = "";
        this.bodyIsHTML = false;
    }

    public Email(String to, String from, String subject, String body, boolean bodyIsHTML) {
        this.to = to;
        this.from = from;
        this.subject = subject;
        this.body = body;
        this.bodyIsHTML = bodyIsHTML;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public boolean isBodyIsHTML() {
        return bodyIsHTML;
    }

    public void setBodyIsHTML(boolean bodyIsHTML) {
        this.bodyIsHTML = bodyIsHTML;
    }
}
