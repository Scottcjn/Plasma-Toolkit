package work.lithos.plasma.other_tests

import work.lithos.plasma.ByteConversion.convertsLongKey

import PlasmaMapLevelDBSuite.{TestLong, convertsTestInt, mockData}
import org.bouncycastle.util.encoders.Hex
import org.ergoplatform.appkit.InputBox
import ManifestSuite.{digestHex, manHex, subtreesHex}
import org.scalatest.funsuite.AnyFunSuite
import scorex.crypto.authds.avltree.batch.VersionedLDBAVLStorage
import scorex.crypto.hash.{Blake2b256, Digest32}
import scorex.db.LDBVersionedStore
import sigma.data.AvlTreeFlags
import work.lithos.plasma.PlasmaParameters
import work.lithos.plasma.collections.{Manifest, PlasmaMap}

import java.io.File

class ManifestSuite extends AnyFunSuite {
  private def testPlasmaMap: PlasmaMap[Long, Long] = {
    val plasmaMap = PlasmaMap[Long, Long](AvlTreeFlags.AllOperationsAllowed, PlasmaParameters.default)
    plasmaMap.insert(1L -> 1L, 2L -> 2L, 3L -> 3L)
    plasmaMap
  }

  test("Check PlasmaMap digest") {
    println(s"Digest ${Hex.toHexString(testPlasmaMap.digest)}")
  }


  test("PlasmaMap and Manifest digest are equal") {
    val oldMap = testPlasmaMap
    val manifest = oldMap.getManifest()
    println(s"Plasma Map Digest: ${oldMap.toString}")
    println(s"Manifest Digest: ${manifest.digestString}")
    println(s"Old Map Digest: ${oldMap.toString}")
    val manString = manifest.toHexStrings
    println(s"Manifest: ${manString._1}")

    for(s <- manString._2) println(s"SubTree: ${s}")
    assert(manifest.digestString == oldMap.toString)
  }

  test("Load a manifest into a new tree"){
    val oldMap = testPlasmaMap
    val newMap = PlasmaMap[Long, Long](AvlTreeFlags.AllOperationsAllowed, PlasmaParameters.default)
    println(s"Init Digest: ${newMap.toString}")

    val oldManf = oldMap.getManifest(255)
    newMap.loadManifest(oldManf)
    println(s"Manifest Digest: ${oldManf.digestString}")
    println(s"Loaded Digest: ${newMap.toString}")
    println(s"Real Digest: ${oldMap.toString}")
    assert(newMap.toString == oldMap.toString && newMap.toString == oldManf.digestString, "Digests must be equal after loading manifests")
  }

  test("No divergence in proofs or digests after loading manifest and generating proof"){
    val oldMap = testPlasmaMap
    val newMap = PlasmaMap[Long, Long](AvlTreeFlags.AllOperationsAllowed, PlasmaParameters.default)

    val oldManf = oldMap.getManifest(255)
    newMap.loadManifest(oldManf)
    newMap.prover.generateProof()
    val newInsertion = newMap.insert(32L -> 32L)
    val oldInsertion = oldMap.insert(32L -> 32L)

    println(s"plasmaDigest: ${oldMap.toString}")
    println(s"newDigest: ${newMap.toString}")
    println(s"newProof: ${newInsertion.proof.toString}")
    println(s"plasmaProof: ${oldInsertion.proof.toString}")
    assert(newMap.toString == oldMap.toString, "Identical operations" +
      " must result in identical digests on a loaded and original PlasmaMap")
    assert(newInsertion.proof.toString == oldInsertion.proof.toString, "Identical operations" +
      " must have identical proofs when on a loaded and original PlasmaMap")
  }

  test("Copy tree via manifest"){
    val oldMap = testPlasmaMap
    val dupMap = oldMap.copy()
    println(s"plasmaDigest: ${oldMap.getManifest().digestString}")
    println(s"dupDigest: ${dupMap.getManifest().digestString}")
    assert(dupMap.toString == oldMap.toString, "Copied trees must have the exact same digest")
  }

  test("Validate deep copy"){
    val oldMap = testPlasmaMap
    val dupMap = oldMap.copy()
    dupMap.insert(32L -> 32L)
    println(s"plasmaDigest: ${oldMap.toString}")
    println(s"dupDigest: ${dupMap.toString}")
    assert(dupMap.toString != oldMap.toString, "Digests should not be equal after operation is performed on a copy")
  }

  test("No divergence in proofs or digests after copying"){
    val oldMap = testPlasmaMap
    val dupMap = oldMap.copy()
    val dupInsertion = dupMap.insert(32L -> 32L)
    val oldInsertion = oldMap.insert(32L -> 32L)

    println(s"plasmaDigest: ${oldMap.toString}")
    println(s"dupDigest: ${dupMap.toString}")
    println(s"dupProof: ${dupInsertion.proof.toString}")
    println(s"plasmaProof: ${oldInsertion.proof.toString}")
    assert(dupMap.toString == oldMap.toString, "Identical operations" +
      " must result in identical digests on a copied and original PlasmaMap")
    assert(dupInsertion.proof.toString == oldInsertion.proof.toString, "Identical operations" +
      " must have identical proofs on a copied and original PlasmaMap")
  }

  test("Load manifest from string constants"){
    val manifest: Manifest = Manifest.fromHexStrings(digestHex, manHex, subtreesHex)
  }
// Test has been removed for the time being and fromHexStrings method deprecated
//  test("Verify string loaded manifests have same digest"){
  //    val oldMap = testPlasmaMap
  //    val manifest: Manifest = Manifest.fromHexStrings(digestHex, manHex, subtreesHex)
  //    val newMap = PlasmaMap[Long, Long](AvlTreeFlags.AllOperationsAllowed, PlasmaParameters.default)
  //    println(s"New map digest: ${newMap.toString}")
  //    assert(newMap.toString != oldMap.toString, "Unloaded map had same digest as current map!")
  //    newMap.loadManifest(manifest)
  //    println(s"New map digest after loading: ${newMap.toString}")
  //    println(s"Old map digest: ${oldMap.toString}")
  //    assert(newMap.toString == oldMap.toString)
  //  }

}

object ManifestSuite {
  private val manHex = "00000020ffffffff0000000201000000000000000002000000000000000000000000000000000000000000000000000000c80100000000000000000100000000000000000000000000000000000000000000000000000041000000000000000000000000000000000000000000000000000000000000000000000000000000000100000000000000000000000000000000000000000000000000000000000000000100000000000000000000000000000000000000000000000000000000000000020000000000000000000000000000000000000000000000000000000000000001000000000000000000000000000000000000000000000000010000000000000000030000000000000000000000000000000000000000000000000000006100000000000000000200000000000000000000000000000000000000000000000000000000000000030000000000000000000000000000000000000000000000000000000000000002000000000000000000000000000000000000000000000000000000000000000003000000000000000000000000000000000000000000000000ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff0000000000000003000000000000000000000000000000000000000000000000"
  private val digestHex = "666f8ca3378c2264f6da9a52bf453a0972151ec60048a3f485d412e3d8a2914102"
  private val subtreesHex = Seq(
    "0000000000000000000000000000000000000000000000000000000000000000000000000000000001000000000000000000000000000000000000000000000000",
    "00000000000000000100000000000000000000000000000000000000000000000000000000000000020000000000000000000000000000000000000000000000000000000000000001000000000000000000000000000000000000000000000000",
    "00000000000000000200000000000000000000000000000000000000000000000000000000000000030000000000000000000000000000000000000000000000000000000000000002000000000000000000000000000000000000000000000000",
    "000000000000000003000000000000000000000000000000000000000000000000ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff0000000000000003000000000000000000000000000000000000000000000000",
  )
}



