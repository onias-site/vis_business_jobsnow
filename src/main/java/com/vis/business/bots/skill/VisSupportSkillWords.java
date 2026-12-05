package com.vis.business.bots.skill;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.crud.CcpSelectUnionAll;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.business.skill.VisSkillWordsByInitials;
import com.vis.entities.VisEntitySkill;

/**
 * The words the support bot operator types in the commands that change the skills directly, without a request of a
 * user ({@code /salvarHabilidade} and {@code /alterarHierarquiaDeHabilidades}, since 2026-12-04): a skill, a synonym or
 * an implicit knowledge is kept in upper case, without the spaces around it and with a single space between its words,
 * as the skills are stored; a list is typed separated by commas.
 */
public final class VisSupportSkillWords {

	/** Utility class; not instantiable. */
	private VisSupportSkillWords() {}

	/** The fewest characters of a skill, as {@code VisJsonCommonsFields.skill}. */
	private static final int MIN_LENGTH = 2;

	/** The most characters of a skill, as {@code VisJsonCommonsFields.skill}. */
	private static final int MAX_LENGTH = 50;

	/** The separators of the texts. */
	enum Separators implements CcpJsonFieldName {
		/** Between the items of a list typed by the operator. */
		COMMA { public String getValue() { return ","; } },
		/** Between the items of a list shown to the operator. */
		COMMA_AND_SPACE { public String getValue() { return ", "; } },
		/** Any sequence of spaces, inside a word. */
		SPACES { public String getValue() { return "\\s+"; } },
		/** A single space. */
		SPACE { public String getValue() { return " "; } },
	}

	/**
	 * The answers that mean an empty list, in the languages of the bot.
	 */
	enum NoItemAnswers implements CcpJsonFieldName {
		/** Portuguese. */
		nenhum,
		/** Portuguese, feminine. */
		nenhuma,
		/** English. */
		none,
		/** Spanish. */
		ninguno,
	}

	/**
	 * The word as the skills are stored: upper case, trimmed, a single space between its words.
	 * @param typed the word typed
	 * @return the word normalized
	 */
	public static String normalize(String typed) {
		String trimmed = typed.trim();
		String spaces = Separators.SPACES.getValue();
		String space = Separators.SPACE.getValue();
		String singleSpaced = trimmed.replaceAll(spaces, space);
		String normalized = singleSpaced.toUpperCase();
		return normalized;
	}

	/**
	 * Whether the answer means an empty list ({@code nenhum}, {@code none}...).
	 * @param typed the answer typed
	 * @return true for an empty list
	 */
	public static boolean isNoItem(String typed) {
		String trimmed = typed.trim();
		String answer = trimmed.toLowerCase();
		NoItemAnswers[] noItemAnswers = NoItemAnswers.values();
		Stream<NoItemAnswers> noItemAnswersStream = Arrays.stream(noItemAnswers);
		boolean noItem = noItemAnswersStream.anyMatch(noItemAnswer -> noItemAnswer.name().equals(answer));
		return noItem;
	}

	/**
	 * The words of a list typed separated by commas, normalized, each one once, in the order typed; the empty ones are
	 * left out.
	 * @param typed the list typed
	 * @return the words
	 */
	public static List<String> split(String typed) {
		String comma = Separators.COMMA.getValue();
		String[] typedWords = typed.split(comma);
		Set<String> words = new LinkedHashSet<>();
		for (String typedWord : typedWords) {
			String word = normalize(typedWord);
			boolean emptyWord = word.isEmpty();
			if(emptyWord) {
				continue;
			}
			words.add(word);
		}
		List<String> wordsList = new ArrayList<>(words);
		return wordsList;
	}

	/**
	 * Whether the word has the size of a skill, from 2 to 50 characters.
	 * @param word the word, normalized
	 * @return true when it has
	 */
	public static boolean hasValidLength(String word) {
		int length = word.length();
		boolean validLength = length >= MIN_LENGTH && length <= MAX_LENGTH;
		return validLength;
	}

	/**
	 * The words without the size of a skill.
	 * @param words the words, normalized
	 * @return the words without the size of a skill
	 */
	public static List<String> getWordsWithInvalidLength(List<String> words) {
		Stream<String> wordsStream = words.stream();
		Stream<String> invalidWordsStream = wordsStream.filter(word -> false == hasValidLength(word));
		List<String> invalidWords = invalidWordsStream.collect(Collectors.toList());
		return invalidWords;
	}

	/**
	 * The words already known as a skill or as a synonym of one, by the groups of initials of the lookup of the skills
	 * ({@link VisSkillWordsByInitials}), the same check of the suggestion of a skill by a user.
	 * @param words the words, normalized
	 * @return the known words
	 */
	public static List<String> getKnownWords(List<String> words) {
		Stream<String> wordsStream = words.stream();
		Stream<String> knownWordsStream = wordsStream.filter(word -> VisSkillWordsByInitials.getWordStatus(word) == 0);
		List<String> knownWords = knownWordsStream.collect(Collectors.toList());
		return knownWords;
	}

	/**
	 * The records of the skills in {@link VisEntitySkill}, read by id in a single union all; a skill without a record
	 * is left out.
	 * @param skills the skills, normalized
	 * @return the records found, by the order of the skills
	 */
	public static List<CcpJsonRepresentation> getSkillRecords(List<String> skills) {
		int skillsCount = skills.size();
		CcpJsonRepresentation[] skillKeys = new CcpJsonRepresentation[skillsCount];
		for (int index = 0; index < skillsCount; index++) {
			String skill = skills.get(index);
			skillKeys[index] = CcpOtherConstants.EMPTY_JSON.put(VisEntitySkill.Fields.skill, skill);
		}

		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpSelectUnionAll unionAll = crud.unionAll(skillKeys, JnDeleteKeysFromCache.INSTANCE, VisEntitySkill.ENTITY);

		List<CcpJsonRepresentation> skillRecords = new ArrayList<>();
		for (CcpJsonRepresentation skillKey : skillKeys) {
			Supplier<CcpJsonRepresentation> skillKeySupplier = skillKey.getJsonSupplier();
			CcpJsonRepresentation skillRecord = VisEntitySkill.ENTITY.getRecordFromUnionAll(unionAll, skillKeySupplier);
			boolean notFound = skillRecord.isEmpty();
			if(notFound) {
				continue;
			}
			skillRecords.add(skillRecord);
		}
		return skillRecords;
	}

	/**
	 * The words of a list shown to the operator, separated by commas.
	 * @param words the words
	 * @return the text
	 */
	public static String join(List<String> words) {
		String commaAndSpace = Separators.COMMA_AND_SPACE.getValue();
		String text = String.join(commaAndSpace, words);
		return text;
	}
}
