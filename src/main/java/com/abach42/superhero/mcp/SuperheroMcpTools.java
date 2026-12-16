package com.abach42.superhero.mcp;

import com.abach42.superhero.ai.RelevantSuperheroesDto;
import com.abach42.superhero.ai.SimilarService;
import com.abach42.superhero.ai.SuperheroEmbeddedTeamDto;
import com.abach42.superhero.ai.SuperheroShortDto;
import com.abach42.superhero.ai.TeamService;
import com.abach42.superhero.ai.contextual.SuperheroRagTeamDto;
import com.abach42.superhero.ai.contextual.TeamContextualService;
import com.abach42.superhero.shared.api.PageMeta;
import com.abach42.superhero.skill.SkillListDto;
import com.abach42.superhero.skill.SkillService;
import com.abach42.superhero.skillprofile.SkillProfileListDto;
import com.abach42.superhero.skillprofile.SkillProfileService;
import com.abach42.superhero.superhero.SuperheroListDto;
import com.abach42.superhero.superhero.SuperheroService;
import jakarta.annotation.Nullable;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * Read-only MCP tools on top of the existing services. Access is checked by the MCP security
 * filter chain (token purpose MCP), see SecurityConfig. Superheroes are returned without user
 * data (email, role).
 */
@Component
public class SuperheroMcpTools {

    static final int DEFAULT_QUANTITY = 5;
    static final int DEFAULT_TEAM_SIZE = 3;
    static final int MAX_QUANTITY = 20;

    private final SuperheroService superheroService;
    private final SkillService skillService;
    private final SkillProfileService skillProfileService;
    private final SimilarService similarService;
    private final TeamService teamService;
    private final TeamContextualService teamContextualService;

    public SuperheroMcpTools(SuperheroService superheroService, SkillService skillService,
            SkillProfileService skillProfileService, SimilarService similarService,
            TeamService teamService, TeamContextualService teamContextualService) {
        this.superheroService = superheroService;
        this.skillService = skillService;
        this.skillProfileService = skillProfileService;
        this.similarService = similarService;
        this.teamService = teamService;
        this.teamContextualService = teamContextualService;
    }

    public record SuperheroPage(List<SuperheroShortDto> superheroes,
                                PageMeta pageMeta) {

    }

    @McpTool(name = "list_superheroes",
            description = "List superheroes page by page, ordered by id. The first page is 0.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SuperheroPage listSuperheroes(
            @McpToolParam(description = "Page number, starting at 0", required = false)
            @Nullable Integer page) {
        SuperheroListDto list = superheroService.retrieveSuperheroList(page);
        List<SuperheroShortDto> heroes = list.superheroes().stream()
                .map(hero -> new SuperheroShortDto(hero.id(), hero.alias(), hero.realName(),
                        hero.dateOfBirth(), hero.gender(), hero.occupation(),
                        hero.originStory()))
                .toList();
        return new SuperheroPage(heroes, list.pageMeta());
    }

    @McpTool(name = "get_superhero",
            description = "Get one superhero by id: alias, real name, birth date, gender, "
                    + "occupation and origin story.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SuperheroShortDto getSuperhero(
            @McpToolParam(description = "Superhero id") Long id) {
        return SuperheroShortDto.fromDomain(superheroService.getSuperhero(id));
    }

    @McpTool(name = "list_skills",
            description = "List all skills a superhero can have.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SkillListDto listSkills() {
        return skillService.getSkillList();
    }

    @McpTool(name = "get_skill_profiles",
            description = "Get the skills of a superhero with their intensity from 1 (low) "
                    + "to 5 (high).",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SkillProfileListDto getSkillProfiles(
            @McpToolParam(description = "Superhero id") Long superheroId) {
        return skillProfileService.retrieveSuperheroSkillProfileList(superheroId);
    }

    @McpTool(name = "search_similar_superheroes",
            description = "Semantic search: find superheroes whose skills and story match a "
                    + "free-text description, with a relevance score.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<RelevantSuperheroesDto> searchSimilarSuperheroes(
            @McpToolParam(description = "Description of the wanted superhero, e.g. "
                    + "'wise peaceful hero who resolves conflicts calmly'") String query,
            @McpToolParam(description = "Maximum number of results, 1 to 20, default 5",
                    required = false) @Nullable Integer quantity) {
        return similarService.searchSimilarHeroes(query, limit(quantity, DEFAULT_QUANTITY));
    }

    @McpTool(name = "recommend_team",
            description = "Recommend a superhero team for a task by semantic skill matching. "
                    + "Fast, returns relevance scores.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SuperheroEmbeddedTeamDto recommendTeam(
            @McpToolParam(description = "Task the team has to solve") String task,
            @McpToolParam(description = "Team size, 1 to 20, default 3", required = false)
            @Nullable Integer teamSize) {
        return teamService.recommendTeam(task, limit(teamSize, DEFAULT_TEAM_SIZE));
    }

    @McpTool(name = "recommend_team_explained",
            description = "Recommend a superhero team for a task with a written explanation "
                    + "from the local language model (RAG). Slower than recommend_team.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SuperheroRagTeamDto recommendTeamExplained(
            @McpToolParam(description = "Task the team has to solve") String task,
            @McpToolParam(description = "Team size, 1 to 20, default 3", required = false)
            @Nullable Integer teamSize) {
        return teamContextualService.generateTeamByRag(task, limit(teamSize, DEFAULT_TEAM_SIZE));
    }

    static int limit(@Nullable Integer requested, int fallback) {
        if (requested == null) {
            return fallback;
        }
        return Math.max(1, Math.min(requested, MAX_QUANTITY));
    }
}
