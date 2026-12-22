package at.htl.sidequest.quest;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class QuestStep {

    @Column(name = "text", nullable = false, length = 80)
    private String text;

    @Column(name = "done", nullable = false)
    private boolean done;

    protected QuestStep() {
    }

    public QuestStep(String text) {
        this.text = text;
    }

    public String getText() { return text; }
    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }
}
