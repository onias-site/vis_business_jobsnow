package com.vis.business.bots.job.posting;

import com.vis.json.transformers.VisSeniorityType;

/**
 * The step of the text of {@code /saveJuniorJobPosting} ({@code /salvarVagaJr}) of the support bot (since 2026-12-16):
 * the same step of {@code /salvarVaga} ({@link VisSupportSaveJobPostingSaveTheText}), the job posting saved for the
 * seniorities {@code estag} and {@code junior}, so it also reaches the group of interns and juniors.
 */
public class VisSupportSaveJuniorJobPostingSaveTheText extends VisSupportSaveJobPostingSaveTheText {
	/** The single instance: the class keeps no state but its seniorities. */
	public final static VisSupportSaveJuniorJobPostingSaveTheText INSTANCE = new VisSupportSaveJuniorJobPostingSaveTheText();

	private VisSupportSaveJuniorJobPostingSaveTheText() {
		super(VisSeniorityType.estag, VisSeniorityType.junior);
	}
}
