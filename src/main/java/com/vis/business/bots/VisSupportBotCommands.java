package com.vis.business.bots;

/**
 * The commands of the support bot that belong to vis: {@code fixSkillHierarchy} (review of the skill hierarchy fix
 * requests) and {@code reviewSkillSuggestion} (review of the skills suggested by the users); {@code allowCommandToUser}
 * and {@code ignoredUsers} went to jn ({@code JnSupportBotCommands}) on 2026-10-23, with the ignoring. vis seeds their
 * configuration in the bot entities of jn (command, steps, names and texts) and the bot runs them by the class names
 * found there, without knowing vis. Until 2026-10-15 they were items of {@code JbSupportBotCommands}, in jb.
 */
public enum VisSupportBotCommands {

	/** Reviews the skill hierarchy fix requests. */
	fixSkillHierarchy,
	/** Reviews the skills suggested by the users. */
	reviewSkillSuggestion,
	/** Checks whether the LinkedIn address of a resume, reported by a recruiter as not opening, is really invalid (since 2026-11-12). */
	verifyLinkedinAddress,
	/** Saves a recruiter in {@code vis_recruiter}, by the e-mail (since 2026-11-14). */
	saveRecruiter,
	/** Saves the text of a job posting in {@code vis_job_posting}, with the resumes that best answer it (since 2026-11-26). */
	saveJobPosting,
	/** Saves the text of a job posting of interns and juniors (seniorities {@code estag} and {@code junior}) in {@code vis_job_posting}, as {@link #saveJobPosting} (since 2026-12-16). */
	saveJuniorJobPosting,
	/** Deletes a recruiter from {@code vis_recruiter} and its twin and records them as unsubscribed, by the e-mail (since 2026-11-30). */
	deleteRecruiter,
	/** Saves a skill in {@code vis_skill}, with its synonyms, without the suggestion of a user: the version of {@link #reviewSkillSuggestion} in which the operator provides the data (since 2026-12-04). */
	saveSkill,
	/** Associates or dissociates skills with an implicit knowledge, without the request of a user: the version of {@link #fixSkillHierarchy} in which the operator provides the data (since 2026-12-04). */
	changeSkillHierarchy,
	/** Decides whether a job posting reported by a user as fake really is (since 2026-12-10): the report accepted locks who posted it and deletes it, the report reverted locks who reported. */
	verifyFakeJobPostingReport,
	;
}
