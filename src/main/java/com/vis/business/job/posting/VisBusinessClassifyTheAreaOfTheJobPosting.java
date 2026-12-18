package com.vis.business.job.posting;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.fields.validation.CcpJsonCommonsFields;
import com.vis.business.skill.VisSkillDictionary;
import com.vis.business.telegram.VisSkillWordsInMemory;
import com.vis.entities.VisEntityJobPosting;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.services.VisServiceSkills;

/**
 * Business before the save of {@code vis_job_posting} (since 2026-12-16, the user's choice), before the search of its
 * skills: tells whether the job posting is of technology. It is when the text has more than
 * {@value #MOST_SKILLS_OF_ANOTHER_AREA} skills of {@code vis_skill} (each skill found once, its parents not counted; more
 * than one until 2026-12-17, when the tools of other areas, such as SAP, ERP and TOTVS, made job postings of accounting
 * and foreign trade technology). A
 * job posting of technology goes on as before (the skills, the search of resumes, the e-mails, the groups of
 * technology); one of another area skips the search and is published only in the groups of every other area
 * ({@link VisJobPostingsPublishing}). The answer is the field {@code technology} of the record. Only
 * {@code vis_job_posting} runs it: the job postings of the groups ({@code vis_instant_message_position_reply}) are
 * still refused without skills.
 */
public class VisBusinessClassifyTheAreaOfTheJobPosting implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessClassifyTheAreaOfTheJobPosting INSTANCE = new VisBusinessClassifyTheAreaOfTheJobPosting();

	private VisBusinessClassifyTheAreaOfTheJobPosting() {}

	/**
	 * The most skills a job posting of another area has: up to three skills (SAP, ERP and TOTVS, say) do not make it of
	 * technology (since 2026-12-17, the user's choice; one until then). The same limit holds for the area of technology
	 * of {@code vis_position} ({@code VisJsonValidatorPositionTechnologyNeedsSkills}, since 2026-12-17).
	 */
	public static final int MOST_SKILLS_OF_ANOTHER_AREA = 3;

	/**
	 * Classifies the job posting.
	 * @param json the record, with {@code description}
	 * @return the record with {@code technology}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String description = json.getAsString(VisEntityJobPosting.Fields.description);
		int skillsOfTheText = countSkills(description);
		boolean technology = skillsOfTheText > MOST_SKILLS_OF_ANOTHER_AREA;
		CcpJsonRepresentation classified = json.put(VisEntityJobPosting.Fields.technology, technology);
		return classified;
	}

	/**
	 * How many skills of {@code vis_skill} the text has: each skill the search of skills of the text finds, once, when
	 * the dictionary has it as a skill of its own; the parents do not count.
	 * @param description the text
	 * @return the number of skills
	 */
	public static int countSkills(String description) {
		CcpJsonRepresentation searchInput = CcpOtherConstants.EMPTY_JSON.put(CcpJsonCommonsFields.text, description);
		CcpJsonRepresentation skillsOfTheText = VisServiceSkills.GetSkillsFromText.execute(searchInput);
		List<CcpJsonRepresentation> foundSkills = skillsOfTheText.getAsJsonList(VisJsonCommonsFields.skill);
		VisSkillWordsInMemory words = VisSkillDictionary.getWords();
		Set<String> knownSkills = new LinkedHashSet<>();
		for (CcpJsonRepresentation foundSkill : foundSkills) {
			String skillName = foundSkill.getAsString(VisJsonCommonsFields.skill);
			boolean unknown = false == words.hasTheSkill(skillName);
			if(unknown) {
				continue;
			}
			knownSkills.add(skillName);
		}
		int skills = knownSkills.size();
		return skills;
	}

	/**
	 * Whether the job posting is of technology: the field {@code technology}, absent in the records saved before
	 * 2026-12-16, all of them of technology.
	 * @param jobPosting the record
	 * @return true when it is of technology
	 */
	public static boolean isOfTechnology(CcpJsonRepresentation jobPosting) {
		boolean notClassified = false == jobPosting.containsAllFields(VisEntityJobPosting.Fields.technology);
		if(notClassified) {
			return true;
		}
		boolean technology = jobPosting.getAsBoolean(VisEntityJobPosting.Fields.technology);
		return technology;
	}
}
