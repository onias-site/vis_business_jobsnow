package com.vis.services;

import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.services.JnService;
import com.vis.business.statistics.VisBusinessMonthsOfTheSkill;
import com.vis.business.statistics.VisBusinessMonthsOfTheSkillInAllRegions;
import com.vis.business.statistics.VisBusinessSkillsOfTheDictionary;
import com.vis.business.statistics.VisBusinessSkillsOfTheMonth;
import com.vis.business.statistics.VisBusinessTopSkillsOfTheHistory;
import com.vis.business.telegram.VisBusinessTelegramGroups;

/**
 * The statistics of the skills, calculated from the positions of Telegram. They are public and read by id (OQL).
 */
public enum VisServiceSkillStatistics implements JnService {
	/** The skills of a month, region and seniority. */
	GetSkillsOfTheMonth{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessSkillsOfTheMonth.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessSkillsOfTheMonth.Fields.class;
		}
	},
	/** The months of a skill in a region and seniority. */
	GetMonthsOfTheSkill{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessMonthsOfTheSkill.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessMonthsOfTheSkill.Fields.class;
		}
	},
	/** The months of a skill in every region and seniority. */
	GetMonthsOfTheSkillInAllRegions{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessMonthsOfTheSkillInAllRegions.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessMonthsOfTheSkillInAllRegions.Fields.class;
		}
	},
	/** The skills named the most in the whole history: the skills the evolution of the skills shows when it opens. */
	GetTopSkillsOfTheHistory{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessTopSkillsOfTheHistory.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessTopSkillsOfTheHistory.Fields.class;
		}
	},
	/** Every skill of the dictionary: the options of the autocomplete of the evolution of the skills. */
	GetSkillsOfTheDictionary{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessSkillsOfTheDictionary.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessSkillsOfTheDictionary.Fields.class;
		}
	},
	/** The links of the Telegram groups read by the load. */
	GetTelegramGroups{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessTelegramGroups.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessTelegramGroups.Fields.class;
		}
	},
	;
}
