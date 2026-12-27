package com.airdrophunter.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureRepositoryTest {
    @Test
    fun authRepositorySelectsRegisterOrLoginOperation() = runBlocking {
        val remote = FakeAuthRemote()
        val repository = AuthRepository(remote)
        repository.authenticate(AuthRequest("tester", "password123"), register = true)
        repository.authenticate(AuthRequest("tester", "password123"), register = false)
        assertEquals(1, remote.registerCalls)
        assertEquals(1, remote.loginCalls)
    }

    @Test
    fun profileRepositoryLoadsProfileAndStatsTogether() = runBlocking {
        val remote = FakeProfileRemote()
        val snapshot = ProfileRepository(remote).load()
        assertEquals("tester", snapshot.profile.username)
        assertEquals(7, snapshot.stats.tracked_projects)
    }

}

private class FakeProfileRemote : ProfileRemoteDataSource {
    override suspend fun getProfile() = UserProfileDto("user-1", "tester", "123456")
    override suspend fun getStats() = UserStatsDto(tracked_projects = 7)
}


private class FakeAuthRemote : AuthRemoteDataSource {
    var registerCalls = 0
    var loginCalls = 0
    private val response = AuthResponse("token", "bearer", "user-1", "tester", "123456")
    override suspend fun register(request: AuthRequest): AuthResponse {
        registerCalls++
        return response
    }
    override suspend fun login(request: AuthRequest): AuthResponse {
        loginCalls++
        return response
    }
}
