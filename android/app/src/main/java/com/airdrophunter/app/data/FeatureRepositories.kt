package com.airdrophunter.app.data

import kotlinx.coroutines.CancellationException

data class ProfileSnapshot(
    val profile: UserProfileDto,
    val stats: UserStatsDto
)

interface ProfileRemoteDataSource {
    suspend fun getProfile(): UserProfileDto
    suspend fun getStats(): UserStatsDto
}

class RetrofitProfileRemoteDataSource(
    private val api: ApiService
) : ProfileRemoteDataSource {
    override suspend fun getProfile(): UserProfileDto = api.getMe()
    override suspend fun getStats(): UserStatsDto = api.getUserStats()
}

class ProfileRepository(
    private val remote: ProfileRemoteDataSource
) {
    suspend fun load(): ProfileSnapshot = ProfileSnapshot(
        profile = remote.getProfile(),
        stats = remote.getStats()
    )
}

interface AuthRemoteDataSource {
    suspend fun register(request: AuthRequest): AuthResponse
    suspend fun login(request: AuthRequest): AuthResponse
}

class RetrofitAuthRemoteDataSource(
    private val api: ApiService
) : AuthRemoteDataSource {
    override suspend fun register(request: AuthRequest): AuthResponse = api.register(request)
    override suspend fun login(request: AuthRequest): AuthResponse = api.login(request)
}

class AuthRepository(
    private val remote: AuthRemoteDataSource
) {
    suspend fun authenticate(request: AuthRequest, register: Boolean): AuthResponse =
        if (register) remote.register(request) else remote.login(request)
}
