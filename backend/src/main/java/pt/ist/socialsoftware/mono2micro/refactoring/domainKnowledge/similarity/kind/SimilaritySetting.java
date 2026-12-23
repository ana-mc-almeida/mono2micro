package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind;

import com.fasterxml.jackson.databind.ObjectMapper;
import pt.ist.socialsoftware.mono2micro.utils.Constants.TraceType;

import java.util.EnumMap;
import java.util.Map;

/**
 * A setting a Similarity request can take besides its linkage type, its profile and its weights, which every kind's form shows (D-029). A
 * kind declares the ones it takes with {@link SimilarityKind#settings()}, and the form shows only those.
 *
 * <p>A Similarity and its request hold their settings as one map keyed by these (D-054). Its values are plain: a number, or an enum constant's
 * name, so they are the same in a request, in memory and in the database, and two maps can be compared.
 */
public enum SimilaritySetting {
	/** How many traces of each functionality are read; 0 reads them all. */
	TRACES_MAX_LIMIT(0) {
		@Override
		Object plain(Object value) {
			return JSON.convertValue(value, Integer.class);
		}
	},
	/** Which of a functionality's traces are read: all, the longest, or the one with more different accesses. */
	TRACE_TYPE(TraceType.ALL.name()) {
		@Override
		Object plain(Object value) {
			return JSON.convertValue(value, TraceType.class).name();
		}
	},
	/** How deep the call graph is followed from each functionality. */
	// FIXME (Phase 2): a call-graph recommendation always runs with depth 2, which the architect can neither see nor choose; whether that is a bug
	// is open (../implementation/docs/open-questions.md, "A call-graph recommendation's depth")
	MAX_DEPTH(2) {
		@Override
		Object plain(Object value) {
			return JSON.convertValue(value, Integer.class);
		}
	};

	private static final ObjectMapper JSON = new ObjectMapper();

	private final Object defaultValue;

	SimilaritySetting(Object defaultValue) {
		this.defaultValue = defaultValue;
	}

	/** {@code value} in its plain form. Throws {@link IllegalArgumentException} if it is not a value of this setting. */
	abstract Object plain(Object value);

	/** The value {@code settings} holds, or this setting's default when it holds none. */
	public Object valueIn(Map<SimilaritySetting, Object> settings) {
		return settings.getOrDefault(this, defaultValue);
	}

	/**
	 * {@code settings} with plain values, leaving out those with none.
	 *
	 * @throws IllegalArgumentException
	 * if a value is not one its setting takes
	 */
	public static Map<SimilaritySetting, Object> plainValues(Map<SimilaritySetting, Object> settings) {
		Map<SimilaritySetting, Object> plain = new EnumMap<>(SimilaritySetting.class);
		if (settings != null)
			settings.forEach((setting, value) -> {
				Object plainValue = value == null ? null : setting.plain(value);
				if (plainValue != null) // an empty string is no number
					plain.put(setting, plainValue);
			});
		return plain;
	}
}
