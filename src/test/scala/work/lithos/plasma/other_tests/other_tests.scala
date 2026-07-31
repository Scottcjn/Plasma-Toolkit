package work.lithos.plasma

import com.google.common.primitives.Longs
import org.ergoplatform.appkit._
import org.ergoplatform.appkit.impl.ErgoTreeContract

import org.ergoplatform.sdk.ErgoId
import org.slf4j.{Logger, LoggerFactory}
import scorex.crypto.authds.ADKey
import sigma.Colls
import sigma.Coll
import sigma.AvlTree
import supertagged.@@
import org.ergoplatform.appkit.scalaapi
import scala.util.Random

package object other_tests {
  private def env(name: String): Option[String] =
    sys.env.get(name).map(_.trim).filter(_.nonEmpty)

  private def parseNetworkType(value: String): NetworkType =
    value.trim.toUpperCase match {
      case "MAINNET" => NetworkType.MAINNET
      case "TESTNET" => NetworkType.TESTNET
      case other => throw new IllegalArgumentException(s"Unsupported ERGO_NETWORK_TYPE '$other'")
    }

  val ergoNodeUrl: Option[String] = env("ERGO_NODE_URL")
  val ergoNetworkType: NetworkType = env("ERGO_NETWORK_TYPE").map(parseNetworkType).getOrElse(NetworkType.MAINNET)
  val ergoExplorerUrl: String =
    env("ERGO_EXPLORER_URL").getOrElse(RestApiErgoClient.getDefaultExplorerUrl(ergoNetworkType))
  val ergoNodeApiKey: String = env("ERGO_NODE_API_KEY").getOrElse("")

  def requireErgoNode(): Unit =
    org.scalatest.Assertions.assume(
      ergoNodeUrl.isDefined,
      "Set ERGO_NODE_URL to run Ergo integration tests that build or sign transactions"
    )

  lazy val ergoClient: ErgoClient =
    RestApiErgoClient.create(ergoNodeUrl.get, ergoNetworkType, ergoNodeApiKey, ergoExplorerUrl)
  val creatorAddress: Address = Address.create("4MQyML64GnzMxZgm")
  val dummyTxId = "ce552663312afc2379a91f803c93e2b10b424f176fbc930055c10def2fd88a5d"
  val dummyToken = "f5cc03963b64d3542b8cea49d5436666a97f6a2d098b7d3b2220e824b5a91819"
  val dummyTokenId: ErgoId = ErgoId.create(dummyToken)
  def logger: Logger = LoggerFactory.getLogger("AVLTests")

  def buildUserBox(value: Long): InputBox = {
    requireErgoNode()
    ergoClient.execute{
      ctx =>
        val inputBox = ctx.newTxBuilder().outBoxBuilder()
          .value(value)
          .contract(new ErgoTreeContract(creatorAddress.getErgoAddress.script, NetworkType.MAINNET))
          .build()
          .convertToInputWith("ce552663312afc2379a91f803c93e2b10b424f176fbc930055c10def2fd88a5d", 0)
        return inputBox
    }
  }

  def buildAVLBox(value: Long, key: Array[Byte], tree: ErgoValue[AvlTree], proof: ErgoValue[Coll[Byte]]): InputBox = {
    requireErgoNode()
    ergoClient.execute{
      ctx =>
        val inputBox = ctx.newTxBuilder().outBoxBuilder()
          .value(value)
          .contract(keyExistContract(key)(ctx))
          .registers(tree, proof)
          .build()
          .convertToInputWith("ce552663312afc2379a91f803c93e2b10b424f176fbc930055c10def2fd88a5d", 0)
        return inputBox
    }
  }

  def buildGetManyAVLBoxes(value: Long, keys: Seq[(Array[Byte], Array[Byte])], tree: ErgoValue[AvlTree], proof: ErgoValue[Coll[Byte]]): Seq[InputBox] = {
    requireErgoNode()
    ergoClient.execute{
      ctx =>
        val ergoValue: ErgoValue[Coll[(Coll[Byte], Coll[Byte])]] =
          ErgoValue.of(Colls.fromArray(keys.toArray.map(k => Colls.fromArray(k._1) -> Colls.fromArray(k._2))),
          ErgoType.pairType(ErgoType.collType(scalaapi.scalaByteType), ErgoType.collType(scalaapi.scalaByteType)))
        val avlBox = ctx.newTxBuilder().outBoxBuilder()
          .value(value / 2)
          .contract(getManyContract(ctx))
          .registers(tree, ergoValue)
          .build()
          .convertToInputWith("ce552663312afc2379a91f803c93e2b10b424f176fbc930055c10def2fd88a5d", 0)

        val proofBox = ctx.newTxBuilder().outBoxBuilder()
          .value(value / 2)
          .contract(sigmaTrueContract(ctx))
          .registers(proof)
          .build()
          .convertToInputWith("ce552663312afc2379a91f803c93e2b10b424f176fbc930055c10def2fd88a5d", 0)
        return Seq(avlBox, proofBox)
    }
  }

  val keyExistScript =
    """
      | {
      | val tree  = SELF.R4[AvlTree].get
      | val proof = SELF.R5[Coll[Byte]].get
      | val key   = const_key
      | val keyExists = tree.get(key, proof).isDefined
      |
      | sigmaProp(keyExists)
      | }
      |""".stripMargin


  val getManyScript =
    """
      | {
      | val tree  = SELF.R4[AvlTree].get
      | val keys  = SELF.R5[Coll[(Coll[Byte], Coll[Byte])]].get
      | val proof = INPUTS(1).R4[Coll[Byte]].get
      | val keysExist = tree.getMany(keys.map{ (k: (Coll[Byte], Coll[Byte]) ) => k._1 }, proof).forall{
      |   (o: Option[Coll[Byte]]) =>
      |     o.isDefined
      | }
      | val keysUpdated = tree.update(keys, proof).isDefined
      | val zero = 0
      | val zeroByte: Byte = 0.toByte
      | val constBytes: Coll[Byte] = Coll(0.toByte, 0.toByte, 0.toByte, 0.toByte)
      | val isOne = byteArrayToLong( keys(0)._2 ).toInt == 2
      | sigmaProp(keysExist && keysUpdated && isOne)
      | }
      |""".stripMargin

  def keyExistContract(key: Array[Byte])(implicit ctx: BlockchainContext) = {
    ctx.compileContract(ConstantsBuilder.create().item("const_key", Colls.fromArray(key)).build(), keyExistScript)
  }

  def getManyContract(implicit ctx: BlockchainContext) = {
    ctx.compileContract(ConstantsBuilder.create().build(), getManyScript)
  }

  def sigmaTrueContract(ctx: BlockchainContext) = {
    ctx.compileContract(ConstantsBuilder.empty(), """ { sigmaProp(true) } """)
  }

  def getInputBoxes: Array[InputBox] = Array(buildUserBox(Parameters.OneErg * 122))

  def dummyProver: ErgoProver = {
    requireErgoNode()
    ergoClient.execute{
      ctx =>
        val prover = ctx.newProverBuilder()
          .withDLogSecret(BigInt.apply(0).bigInteger)
          .build()

        return prover
    }
  }

  def randomLongKey: Array[Byte] @@ ADKey.Tag = {
    ADKey @@ Longs.toByteArray(Random.nextInt(100000) + Parameters.MinFee)
  }



}
