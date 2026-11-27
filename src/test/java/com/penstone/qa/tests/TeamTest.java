package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.Team;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

@Feature("Team")
public class TeamTest extends BaseTest {

    @Test(groups = Groups.REGRESSION)
    @Description("Both team members are shown with a name and what they build")
    public void teamMembersWithRoles() {
        Team team = openHome().team();
        assertThat(team.heading()).isEqualTo("Who you’ll work with");
        assertThat(team.members()).extracting(Team.Member::name).isEqualTo(CONTENT.team());
        assertThat(team.members()).allSatisfy(m -> assertThat(m.role()).as("%s role", m.name()).isNotBlank());
    }
}
