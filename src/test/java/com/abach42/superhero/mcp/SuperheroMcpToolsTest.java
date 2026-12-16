package com.abach42.superhero.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.abach42.superhero.ai.SimilarService;
import com.abach42.superhero.ai.SuperheroShortDto;
import com.abach42.superhero.ai.TeamService;
import com.abach42.superhero.ai.contextual.TeamContextualService;
import com.abach42.superhero.skill.SkillService;
import com.abach42.superhero.skillprofile.SkillProfileService;
import com.abach42.superhero.superhero.SuperheroDto;
import com.abach42.superhero.superhero.SuperheroListDto;
import com.abach42.superhero.superhero.SuperheroService;
import com.abach42.superhero.testconfiguration.TestStubs;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tags(value = {@Tag("unit"), @Tag("mcp")})
@ExtendWith(MockitoExtension.class)
class SuperheroMcpToolsTest {

    @Mock
    private SuperheroService superheroService;

    @Mock
    private SkillService skillService;

    @Mock
    private SkillProfileService skillProfileService;

    @Mock
    private SimilarService similarService;

    @Mock
    private TeamService teamService;

    @Mock
    private TeamContextualService teamContextualService;

    private SuperheroMcpTools subject;

    @BeforeEach
    void setUp() {
        subject = new SuperheroMcpTools(superheroService, skillService, skillProfileService,
                similarService, teamService, teamContextualService);
    }

    @Test
    @DisplayName("list_superheroes returns heroes without user data")
    void listSuperheroesDropsUserData() {
        SuperheroDto hero = TestStubs.getSuperheroDtoStub();
        given(superheroService.retrieveSuperheroList(0))
                .willReturn(new SuperheroListDto(List.of(hero), null));

        SuperheroMcpTools.SuperheroPage page = subject.listSuperheroes(0);

        assertThat(page.superheroes()).singleElement()
                .isEqualTo(new SuperheroShortDto(hero.id(), hero.alias(), hero.realName(),
                        hero.dateOfBirth(), hero.gender(), hero.occupation(),
                        hero.originStory()));
    }

    @Test
    @DisplayName("get_superhero maps the entity to the short dto")
    void getSuperheroMapsToShortDto() {
        given(superheroService.getSuperhero(1L)).willReturn(TestStubs.getSuperheroStub());

        assertThat(subject.getSuperhero(1L))
                .isEqualTo(SuperheroShortDto.fromDomain(TestStubs.getSuperheroStub()));
    }

    @Test
    @DisplayName("AI tools use defaults when no size is given")
    void aiToolsUseDefaults() {
        subject.searchSimilarSuperheroes("calm hero", null);
        subject.recommendTeam("stop robots", null);
        subject.recommendTeamExplained("stop robots", null);

        verify(similarService).searchSimilarHeroes("calm hero",
                SuperheroMcpTools.DEFAULT_QUANTITY);
        verify(teamService).recommendTeam("stop robots", SuperheroMcpTools.DEFAULT_TEAM_SIZE);
        verify(teamContextualService).generateTeamByRag("stop robots",
                SuperheroMcpTools.DEFAULT_TEAM_SIZE);
    }

    @Test
    @DisplayName("sizes are kept between 1 and the maximum")
    void sizesAreLimited() {
        assertThat(SuperheroMcpTools.limit(0, 3)).isEqualTo(1);
        assertThat(SuperheroMcpTools.limit(7, 3)).isEqualTo(7);
        assertThat(SuperheroMcpTools.limit(500, 3)).isEqualTo(SuperheroMcpTools.MAX_QUANTITY);
    }
}
