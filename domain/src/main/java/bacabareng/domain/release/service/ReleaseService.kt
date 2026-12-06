package bacabareng.domain.release.service

import bacabareng.domain.release.interactor.GetApplicationRelease
import bacabareng.domain.release.model.Release

interface ReleaseService {

    suspend fun latest(arguments: GetApplicationRelease.Arguments): Release?
}
