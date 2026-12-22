package pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@JsonDeserialize(using = ReducedTraceElementDtoDeserializer.class)
public abstract class ReducedTraceElementDto {
	protected int occurrences;

	public int getOccurrences() { return occurrences; }

	public void setOccurrences(int occurrences) { this.occurrences = occurrences; }
}
