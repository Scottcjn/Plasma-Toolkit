package work.lithos.plasma.other_tests

import com.google.common.primitives.{Ints, Longs}
import work.lithos.plasma.ByteConversion.convertsLongKey
import PlasmaMapLevelDBSuite.{TestLong, convertsTestInt, mockData}
import org.bouncycastle.util.encoders.Hex
import org.ergoplatform.appkit.impl.ErgoTreeContract
import org.ergoplatform.appkit.{Address, InputBox, Parameters}
import org.ergoplatform.sdk.ErgoId
import org.scalatest.funsuite.AnyFunSuite
import scorex.crypto.authds.avltree.batch.VersionedLDBAVLStorage
import scorex.crypto.hash.{Blake2b256, Digest32}
import scorex.db.LDBVersionedStore
import sigma.ast.ErgoTree
import sigma.data.AvlTreeFlags
import work.lithos.plasma.{ByteConversion, PlasmaParameters}
import work.lithos.plasma.collections.PlasmaMap

import java.io.File
import scala.collection.immutable
import scala.jdk.CollectionConverters._


class PlasmaMapLevelDBSuite extends AnyFunSuite {

  private var map: PlasmaMap[Long, TestLong] = _



  test("Create PlasmaMap") {

    map = new PlasmaMap[Long, TestLong]( AvlTreeFlags.AllOperationsAllowed, PlasmaParameters.default)
    println(s"Digest ${Hex.toHexString(map.digest)}")
  }

  test("Add values") {
    val result = map.insert(mockData: _*)

    println(s"Result: ${result}")
    println(s"Digest: ${Hex.toHexString(map.digest)}")
    println(s"Tree height: ${map.prover.rootNodeHeight}")
  }

  test("lookup id 1") {
        val result = map.lookUp(mockData.head._1)
        println(s"Result: ${result}")
  }

  test("Place in box") {
        requireErgoNode()
        val result = map.lookUp(mockData.head._1)
        println(Longs.toByteArray(mockData.head._1).length)
        println(s"Result: ${result}")
        val box = buildAVLBox(Parameters.OneErg, Longs.toByteArray(mockData.head._1), map.ergoValue, result.proof.ergoValue)
        println(box.toJson(true))
  }

    test("Spend box"){
      requireErgoNode()
      val randomLongs = for(i <- 1L to 80L) yield i -> TestLong(i.toInt + 1)
      println(randomLongs + " - random int")
      val oldErgoValue = map.ergoValue
      val result = map.update(randomLongs:_*)
      println(s"Result: ${result}")
      val boxes = buildGetManyAVLBoxes(Parameters.OneErg, randomLongs.map(l => ByteConversion.convertsLongKey.convertToBytes(l._1) -> convertsTestInt.convertToBytes(l._2)), oldErgoValue, result.proof.ergoValue)
      println(boxes.head.toJson(true))
      ergoClient.execute{
        ctx =>
          val txB = ctx.newTxBuilder()
          val outB = txB.outBoxBuilder()
          val out = outB
            .value(Parameters.OneErg - Parameters.MinFee)
            .contract(new ErgoTreeContract(boxes.head.getErgoTree, ctx.getNetworkType))
            .build()

          val uTx = txB
            .boxesToSpend(boxes.asJava)
            .outputs(out)
            .fee(Parameters.MinFee)
            .sendChangeTo(Address.fromErgoTree(boxes.head.getErgoTree, ctx.getNetworkType).getErgoAddress)
            .build()

          val sTx = dummyProver.sign(uTx)
          println(s"Tx Cost: ${sTx.getCost}")
          println(s"Tx json: ${sTx.toJson(true)}")
          println(s"AVL box size: ${boxes.head.getBytes.length}")
          println(s"Proof box size: ${boxes(1).getBytes.length}")
          println(randomLongs + " - random int")
          println("Test finished successfully!")
      }
    }
}

object PlasmaMapLevelDBSuite {

  case class TestLong(i: Long)

  implicit val convertsTestInt: ByteConversion[TestLong] = new ByteConversion[TestLong] {
    override def convertToBytes(t: TestLong): Array[Byte] = Longs.toByteArray(t.i)

    override def convertFromBytes(bytes: Array[Byte]): TestLong = TestLong(Longs.fromByteArray(bytes))
  }

  val mockData: Seq[(Long, TestLong)] = for(i <- 1L to 1000) yield i -> TestLong(i)

  def ergoId(str: String):    ErgoId = ErgoId.create(str)
  def ergoTree(str: String):  ErgoTree = Address.create(str).getErgoAddress.script

}

