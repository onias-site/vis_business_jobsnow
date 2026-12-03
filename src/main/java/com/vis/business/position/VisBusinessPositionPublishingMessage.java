package com.vis.business.position;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.utils.JnLanguage;
import com.vis.business.recruiter.resumes.VisBusinessSendResumesToRecruiters;
import com.vis.business.recruiter.resumes.VisMetropolitanRegions;
import com.vis.business.recruiter.resumes.VisRecruiterResumesFields;
import com.vis.business.recruiter.resumes.VisRecruiterResumesTexts;
import com.vis.entities.VisEntityPosition;
import com.vis.json.fields.validation.VisJsonFieldsPositionContact;

/**
 * The message of a position in the groups of instant messages (since 2026-11-24), html of Telegram: the header in bold
 * with the link to the resume form, the summary of the position (title, area, seniorities, regions and the contacts; the
 * salary ranges stay out), the description of the position (since 2026-12-02) and the footer in bold with the link to the
 * positions of the recruiter. The regions are the names of the metropolitan regions of the ddds ("São Paulo – SP", since
 * 2026-12-02), the home office first; every region chosen is "Aceita home office ou qualquer lugar do país" (or "Qualquer
 * lugar do país", without the home office). The texts are system messages ({@link VisRecruiterResumesTexts}); what the
 * recruiter typed is escaped. Up to {@value VisBusinessPublishPositionsInTheGroups#TELEGRAM_LIMIT} characters it is one
 * piece; longer, the parts (header and summary, description, footer) go in as few pieces as fit, each one sent as an
 * answer to the one before; a part longer than the limit is cut at it, never in the middle of an entity or a tag.
 */
public class VisBusinessPositionPublishingMessage implements CcpBusiness {

	/** The output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The pieces of the message, each one a message of its own. */
		pieces,
	}

	/** The texts of this class. */
	static enum Constants implements CcpJsonFieldName {
		HOME_OFFICE_DDD { public String getValue() { return "10"; } },
		LINE_BREAK { public String getValue() { return "\n"; } },
		PARAGRAPH { public String getValue() { return "\n\n"; } },
		COMMA { public String getValue() { return ", "; } },
		AMPERSAND { public String getValue() { return "&"; } },
		AMPERSAND_ESCAPED { public String getValue() { return "&amp;"; } },
		LESS_THAN { public String getValue() { return "<"; } },
		LESS_THAN_ESCAPED { public String getValue() { return "&lt;"; } },
		GREATER_THAN { public String getValue() { return ">"; } },
		GREATER_THAN_ESCAPED { public String getValue() { return "&gt;"; } },
		DECIMAL_ZERO { public String getValue() { return ".0"; } },
		NOTHING { public String getValue() { return ""; } },
		SEMICOLON { public String getValue() { return ";"; } },
	}

	/** The language of the groups of positions. */
	static final JnLanguage LANGUAGE = JnLanguage.portuguese;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPositionPublishingMessage INSTANCE = new VisBusinessPositionPublishingMessage();

	private VisBusinessPositionPublishingMessage() {}

	public CcpJsonRepresentation apply(CcpJsonRepresentation position) {
		CcpJsonRepresentation linkAddresses = VisBusinessSendResumesToRecruiters.getLinkAddresses();
		String frontendUrl = linkAddresses.getAsString(VisRecruiterResumesFields.frontendUrl);
		CcpJsonRepresentation linkValues = CcpOtherConstants.EMPTY_JSON.put(VisRecruiterResumesFields.frontendUrl, frontendUrl);
		String header = VisRecruiterResumesTexts.positionPublishingHeader.getMessage(LANGUAGE, linkValues);
		String footer = VisRecruiterResumesTexts.positionPublishingFooter.getMessage(LANGUAGE, linkValues);
		String summary = getSummary(position);
		String paragraph = Constants.PARAGRAPH.getValue();
		String headerAndSummary = header + paragraph + summary;
		String description = getDescription(position);
		boolean hasDescription = false == description.isEmpty();
		List<String> parts = hasDescription ? List.of(headerAndSummary, description, footer) : List.of(headerAndSummary, footer);
		List<String> pieces = getPieces(parts);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(Fields.pieces, pieces);
		return response;
	}

	// the parts in as few pieces as fit in the limit, in their order; a part longer than the limit is cut at it
	private static List<String> getPieces(List<String> parts) {
		String paragraph = Constants.PARAGRAPH.getValue();
		int limit = VisBusinessPublishPositionsInTheGroups.TELEGRAM_LIMIT;
		List<String> pieces = new ArrayList<>();
		String current = Constants.NOTHING.getValue();
		for (String part : parts) {
			String fittingPart = cutAtTheLimit(part, limit);
			boolean firstOfThePiece = current.isEmpty();
			if(firstOfThePiece) {
				current = fittingPart;
				continue;
			}
			String joined = current + paragraph + fittingPart;
			boolean fits = joined.length() <= limit;
			if(fits) {
				current = joined;
				continue;
			}
			pieces.add(current);
			current = fittingPart;
		}
		pieces.add(current);
		return pieces;
	}

	// the html of Telegram refuses an entity (&amp;) or a tag cut in the middle
	private static String cutAtTheLimit(String text, int limit) {
		boolean fits = text.length() <= limit;
		if(fits) {
			return text;
		}
		String cut = text.substring(0, limit);
		String ampersand = Constants.AMPERSAND.getValue();
		String semicolon = Constants.SEMICOLON.getValue();
		int lastAmpersand = cut.lastIndexOf(ampersand);
		int lastSemicolon = cut.lastIndexOf(semicolon);
		String withoutHalfEntity = lastAmpersand > lastSemicolon ? cut.substring(0, lastAmpersand) : cut;
		String lessThan = Constants.LESS_THAN.getValue();
		String greaterThan = Constants.GREATER_THAN.getValue();
		int lastLessThan = withoutHalfEntity.lastIndexOf(lessThan);
		int lastGreaterThan = withoutHalfEntity.lastIndexOf(greaterThan);
		String withoutHalfTag = lastLessThan > lastGreaterThan ? withoutHalfEntity.substring(0, lastLessThan) : withoutHalfEntity;
		return withoutHalfTag;
	}

	// the description typed by the recruiter, escaped; empty when the position has none
	private static String getDescription(CcpJsonRepresentation position) {
		String description = position.getOrDefault(VisEntityPosition.Fields.description, () -> Constants.NOTHING.getValue());
		String trimmed = description.trim();
		boolean noDescription = trimmed.isEmpty();
		if(noDescription) {
			return trimmed;
		}
		String escapedDescription = escape(trimmed);
		String descriptionPart = getLine(VisRecruiterResumesTexts.positionPublishingDescription, escapedDescription);
		return descriptionPart;
	}

	private static String getSummary(CcpJsonRepresentation position) {
		List<String> lines = new ArrayList<>();
		String title = position.getAsString(VisEntityPosition.Fields.title);
		String escapedTitle = escape(title);
		String titleLine = getLine(VisRecruiterResumesTexts.positionPublishingTitle, escapedTitle);
		lines.add(titleLine);
		Double resumeTypeNumber = position.getAsDoubleNumber(VisEntityPosition.Fields.resumeType);
		int resumeType = resumeTypeNumber.intValue();
		VisRecruiterResumesTexts resumeTypeText = VisRecruiterResumesTexts.of(VisRecruiterResumesTexts.Prefixes.resumeType_, resumeType);
		String area = resumeTypeText.getMessage(LANGUAGE);
		String areaLine = getLine(VisRecruiterResumesTexts.positionPublishingArea, area);
		lines.add(areaLine);
		String seniorities = getSeniorities(position);
		String seniorityLine = getLine(VisRecruiterResumesTexts.positionPublishingSeniority, seniorities);
		lines.add(seniorityLine);
		String regions = getRegions(position);
		String regionsLine = getLine(VisRecruiterResumesTexts.positionPublishingRegions, regions);
		lines.add(regionsLine);
		String contactsTitle = VisRecruiterResumesTexts.positionPublishingContacts.getMessage(LANGUAGE);
		lines.add(contactsTitle);
		List<CcpJsonRepresentation> contacts = position.getAsJsonList(VisEntityPosition.Fields.contact);
		for (CcpJsonRepresentation contact : contacts) {
			String type = contact.getAsString(VisJsonFieldsPositionContact.type);
			String value = contact.getAsString(VisJsonFieldsPositionContact.value);
			String escapedValue = escape(value);
			VisRecruiterResumesTexts contactText = VisRecruiterResumesTexts.of(VisRecruiterResumesTexts.Prefixes.positionPublishingContact_, type);
			String contactLine = getLine(contactText, escapedValue);
			lines.add(contactLine);
		}
		String lineBreak = Constants.LINE_BREAK.getValue();
		String summary = String.join(lineBreak, lines);
		return summary;
	}

	// the positions saved before 2026-11-23 keep a single seniority as a text
	private static String getSeniorities(CcpJsonRepresentation position) {
		Object seniority = position.getOrDefault(VisEntityPosition.Fields.seniority, () -> List.of());
		boolean singleSeniority = seniority instanceof String;
		List<String> seniorities = singleSeniority ? List.of((String) seniority) : position.getAsStringList(VisEntityPosition.Fields.seniority);
		List<String> names = new ArrayList<>();
		for (String seniorityName : seniorities) {
			VisRecruiterResumesTexts seniorityText = VisRecruiterResumesTexts.of(VisRecruiterResumesTexts.Prefixes.seniority_, seniorityName);
			String name = seniorityText.getMessage(LANGUAGE);
			names.add(name);
		}
		String comma = Constants.COMMA.getValue();
		String joined = String.join(comma, names);
		return joined;
	}

	/**
	 * The regions of the ddds of the position (since 2026-12-02, the names of the metropolitan regions instead of the
	 * numbers): every region chosen is "Aceita home office ou qualquer lugar do país" (with the home office) or "Qualquer
	 * lugar do país"; otherwise the home office first, by its name, then the name of each region. A ddd without a region
	 * keeps its number.
	 */
	private static String getRegions(CcpJsonRepresentation position) {
		List<String> ddds = position.getAsStringList(VisEntityPosition.Fields.ddd);
		String decimalZero = Constants.DECIMAL_ZERO.getValue();
		String homeOfficeDdd = Constants.HOME_OFFICE_DDD.getValue();
		String nothing = Constants.NOTHING.getValue();
		boolean homeOffice = false;
		Set<String> regionNames = new LinkedHashSet<>();
		for (String ddd : ddds) {
			String wholeDdd = ddd.replace(decimalZero, nothing);
			boolean homeOfficeDddFound = homeOfficeDdd.equals(wholeDdd);
			if(homeOfficeDddFound) {
				homeOffice = true;
				continue;
			}
			int dddNumber = Integer.parseInt(wholeDdd);
			Optional<VisMetropolitanRegions> region = VisMetropolitanRegions.fromDdd(dddNumber);
			String regionName = region.map(VisMetropolitanRegions::getValue).orElse(wholeDdd);
			regionNames.add(regionName);
		}
		VisMetropolitanRegions[] allRegions = VisMetropolitanRegions.values();
		boolean everyRegion = regionNames.size() >= allRegions.length;
		if(everyRegion) {
			VisRecruiterResumesTexts anyRegion = homeOffice ? VisRecruiterResumesTexts.positionPublishingAnyRegion : VisRecruiterResumesTexts.positionPublishingAnyRegionOnSite;
			return anyRegion.getMessage(LANGUAGE);
		}
		String homeOfficeName = VisRecruiterResumesTexts.positionPublishingHomeOffice.getMessage(LANGUAGE);
		List<String> regions = homeOffice ? new ArrayList<>(List.of(homeOfficeName)) : new ArrayList<>();
		regions.addAll(regionNames);
		String comma = Constants.COMMA.getValue();
		String joined = String.join(comma, regions);
		return joined;
	}

	private static String getLine(VisRecruiterResumesTexts text, String value) {
		CcpJsonRepresentation values = CcpOtherConstants.EMPTY_JSON.put(VisJsonFieldsPositionContact.value, value);
		String line = text.getMessage(LANGUAGE, values);
		return line;
	}

	// what the recruiter typed cannot open a tag in the html of Telegram
	private static String escape(String text) {
		String withoutAmpersand = text.replace(Constants.AMPERSAND.getValue(), Constants.AMPERSAND_ESCAPED.getValue());
		String withoutLessThan = withoutAmpersand.replace(Constants.LESS_THAN.getValue(), Constants.LESS_THAN_ESCAPED.getValue());
		String escaped = withoutLessThan.replace(Constants.GREATER_THAN.getValue(), Constants.GREATER_THAN_ESCAPED.getValue());
		return escaped;
	}
}
